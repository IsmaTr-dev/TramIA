"""Una fase de la prueba por proceso: pedir, decidir o preguntar. Código desechable."""

import argparse
import asyncio
import json
import os
import signal
from pathlib import Path

from claude_agent_sdk import (
    AssistantMessage,
    ClaudeAgentOptions,
    HookMatcher,
    ResultMessage,
    SystemMessage,
    TextBlock,
    ToolResultBlock,
    ToolUseBlock,
    UserMessage,
    create_sdk_mcp_server,
    query,
    tool,
)

from guardia import SERVIDOR, Presupuesto, decidir

MODELO = os.environ.get("SPIKE_MODELO", "claude-haiku-5-5")
SISTEMA = (
    "Eres un asistente de pruebas. Haz exactamente lo que se pide con las herramientas "
    "disponibles. Si el usuario rechaza una escritura, no la repitas: dilo."
)


def limpiar_entorno(env_file: Path | None) -> None:
    """Quita lo heredado de otras sesiones de Claude y deja solo el token de la suscripción."""
    token = os.environ.get("CLAUDE_CODE_OAUTH_TOKEN")
    if not token and env_file:
        for linea in env_file.read_text().splitlines():
            if linea.startswith("CLAUDE_CODE_OAUTH_TOKEN="):
                token = linea.partition("=")[2].strip().strip("\"'")
    for nombre in list(os.environ):
        if nombre.startswith(("CLAUDE", "ANTHROPIC")):
            del os.environ[nombre]
    if not token:
        raise SystemExit("Falta CLAUDE_CODE_OAUTH_TOKEN")
    os.environ["CLAUDE_CODE_OAUTH_TOKEN"] = token


class Estado:
    def __init__(self, raiz: Path):
        self.raiz = raiz
        for carpeta in (raiz, raiz / "cwd", raiz / "claude"):
            carpeta.mkdir(parents=True, exist_ok=True)

    def decision(self, tool_use_id: str) -> dict | None:
        ruta = self.raiz / f"decision-{tool_use_id}.json"
        return json.loads(ruta.read_text()) if ruta.exists() else None

    def reservar(self, tool_use_id: str) -> bool:
        try:
            (self.raiz / f"reserva-{tool_use_id}").touch(exist_ok=False)
        except FileExistsError:
            return False
        return True

    def anotar(self, fichero: str, dato: dict) -> None:
        with open(self.raiz / fichero, "a") as f:
            f.write(json.dumps(dato, ensure_ascii=False) + "\n")


def opciones(estado: Estado, args, sesion: str | None) -> ClaudeAgentOptions:
    @tool("consultar_expediente", "Consulta un expediente por número", {"numero": str})
    async def consultar(entrada):
        return {"content": [{"type": "text", "text": f"{entrada['numero']}: en Valoración"}]}

    @tool("anotar_nota", "Escribe una nota en un expediente", {"numero": str, "texto": str})
    async def anotar(entrada):
        estado.anotar("escrituras.log", entrada)
        if args.matar_tras_escribir:
            os.killpg(os.getpgrp(), signal.SIGKILL)  # como un reinicio del contenedor
        return {"content": [{"type": "text", "text": "Nota guardada"}]}

    async def guardia(datos, tool_use_id, contexto):
        nombre, entrada = datos["tool_name"], datos["tool_input"]
        reservar = (lambda _: True) if args.sin_proteccion else estado.reservar
        decision, motivo = decidir(
            nombre, entrada, tool_use_id, estado.decision(tool_use_id), reservar
        )
        estado.anotar(
            "hook.log",
            {"tool": nombre, "id": tool_use_id, "entrada": entrada, "decision": decision},
        )
        return {
            "hookSpecificOutput": {
                "hookEventName": "PreToolUse",
                "permissionDecision": decision,
                "permissionDecisionReason": motivo,
            }
        }

    return ClaudeAgentOptions(
        model=MODELO,
        system_prompt=SISTEMA,
        tools=[],
        mcp_servers={SERVIDOR: create_sdk_mcp_server(SERVIDOR, tools=[consultar, anotar])},
        strict_mcp_config=True,
        setting_sources=[],
        hooks={"PreToolUse": [HookMatcher(hooks=[guardia], on_failure="block")]},
        permission_mode="dontAsk",
        max_turns=6,
        max_budget_usd=0.05,
        cwd=estado.raiz / "cwd",
        env={"ENABLE_TOOL_SEARCH": "false", "CLAUDE_CONFIG_DIR": str(estado.raiz / "claude")},
        resume=sesion,
    )


async def sin_prompt():
    return
    yield


async def ejecutar(estado: Estado, args, prompt, sesion: str | None) -> dict:
    presupuesto = Presupuesto(args.coste, tope=1.0)
    presupuesto.comprobar(margen=0.05)
    salida = {"herramientas": None, "llamadas": [], "resultados": [], "textos": []}
    try:
        async for m in query(prompt=prompt, options=opciones(estado, args, sesion)):
            if isinstance(m, SystemMessage) and m.subtype == "init":
                salida["herramientas"] = m.data.get("tools")
                salida["cli"] = m.data.get("claude_code_version")
                salida["origen_clave"] = m.data.get("apiKeySource")
            elif isinstance(m, AssistantMessage):
                for b in m.content:
                    if isinstance(b, ToolUseBlock):
                        salida["llamadas"].append(
                            {"mensaje": m.message_id, "id": b.id, "tool": b.name}
                        )
                    elif isinstance(b, TextBlock):
                        salida["textos"].append(b.text)
            elif isinstance(m, UserMessage) and isinstance(m.content, list):
                for b in m.content:
                    if isinstance(b, ToolResultBlock):
                        salida["resultados"].append(
                            {"id": b.tool_use_id, "error": b.is_error, "texto": str(b.content)}
                        )
            elif isinstance(m, ResultMessage):
                salida |= {
                    "sesion": m.session_id,
                    "subtype": m.subtype,
                    "stop_reason": m.stop_reason,
                    "coste": m.total_cost_usd,
                    "turnos": m.num_turns,
                    "result": m.result,
                    "pendiente": vars(m.deferred_tool_use) if m.deferred_tool_use else None,
                }
                presupuesto.registrar(m.session_id, m.total_cost_usd or 0.0)
    except Exception as error:  # noqa: BLE001  query() lanza tras un resultado de error
        salida["excepcion"] = f"{type(error).__name__}: {error}"
    if salida.get("pendiente"):
        pendiente = {"sesion": salida["sesion"], **salida["pendiente"]}
        (estado.raiz / "pendiente.json").write_text(json.dumps(pendiente, ensure_ascii=False))
    return salida


def main() -> None:
    p = argparse.ArgumentParser()
    p.add_argument("fase", choices=["pedir", "decidir", "preguntar"])
    p.add_argument("texto", help="prompt, o 'aprobar' / 'rechazar' en la fase decidir")
    p.add_argument("--estado", type=Path, required=True)
    p.add_argument("--coste", type=Path, required=True)
    p.add_argument("--env-file", type=Path)
    p.add_argument("--sin-proteccion", action="store_true")
    p.add_argument("--matar-tras-escribir", action="store_true")
    args = p.parse_args()
    limpiar_entorno(args.env_file)
    estado = Estado(args.estado.resolve())

    prompt, sesion = args.texto, None
    if args.fase != "pedir":
        pendiente = json.loads((estado.raiz / "pendiente.json").read_text())
        sesion = pendiente["sesion"]
    if args.fase == "decidir":
        if args.texto not in ("aprobar", "rechazar"):
            p.error("usa 'aprobar' o 'rechazar'")
        ruta = estado.raiz / f"decision-{pendiente['id']}.json"
        dato = {"aprobada": args.texto == "aprobar", "entrada": pendiente["input"]}
        ruta.write_text(json.dumps(dato, ensure_ascii=False))
        prompt = sin_prompt()

    print(json.dumps(asyncio.run(ejecutar(estado, args, prompt, sesion)), ensure_ascii=False))


if __name__ == "__main__":
    main()
