"""Lanza cada fase en un proceso (o contenedor) nuevo y comprueba lo que queda escrito."""

import argparse
import json
import os
import subprocess
import sys
from pathlib import Path

AQUI = Path(__file__).parent
UNA = "Consulta el expediente EXP-1 y después anota en él la nota 'revisado'."
DOS = (
    "Anota la nota 'uno' en EXP-1 y la nota 'dos' en EXP-2. Haz las dos llamadas a anotar_nota "
    "a la vez, en la misma respuesta."
)


class Banco:
    def __init__(self, args):
        self.imagen, self.volumen = args.imagen, args.volumen
        self.base = Path("/datos") if args.imagen else args.base.resolve()
        self.entorno = dict(os.environ)
        for linea in args.env_file.read_text().splitlines():
            if linea.startswith("CLAUDE_CODE_OAUTH_TOKEN="):
                self.entorno["CLAUDE_CODE_OAUTH_TOKEN"] = linea.partition("=")[2].strip()

    def _docker(self, *comando):
        return [
            "docker", "run", "--rm", "--init", "-e", "CLAUDE_CODE_OAUTH_TOKEN",
            "-v", f"{self.volumen}:/datos", self.imagen, *comando,
        ]  # fmt: skip

    def lanzar(self, caso, fase, texto, *extra):
        argumentos = [
            "agente.py", fase, texto, "--estado", str(self.base / caso),
            "--coste", str(self.base / "coste.json"), *extra,
        ]  # fmt: skip
        comando = (
            self._docker("python", *argumentos)
            if self.imagen
            else [sys.executable, str(AQUI / argumentos[0]), *argumentos[1:]]
        )
        return subprocess.Popen(
            comando, env=self.entorno, stdout=subprocess.PIPE, stderr=subprocess.PIPE,
            text=True, start_new_session=True,
        )  # fmt: skip

    def recoger(self, proceso):
        salida, error = proceso.communicate(timeout=240)
        if not salida.strip():
            return {"muerto": proceso.returncode, "stderr": error[-600:]}
        return json.loads(salida.strip().splitlines()[-1])

    def fase(self, caso, fase, texto, *extra):
        return self.recoger(self.lanzar(caso, fase, texto, *extra))

    def leer(self, caso, fichero):
        ruta = self.base / caso / fichero
        if self.imagen:
            texto = subprocess.run(
                self._docker("cat", str(ruta)),
                check=False,
                capture_output=True,
                text=True,
                env=self.entorno,
            ).stdout
        else:
            texto = ruta.read_text() if ruta.exists() else ""
        return [json.loads(x) for x in texto.splitlines()]

    def escrituras(self, caso):
        return self.leer(caso, "escrituras.log")


def resumen(r):
    claves = ("stop_reason", "subtype", "turnos", "coste", "excepcion", "muerto", "stderr")
    corto = {k: r[k] for k in claves if r.get(k) is not None}
    corto["llamadas"] = [
        f"{x['tool'].split('__')[-1]}@{x['mensaje'][-4:]}" for x in r.get("llamadas", [])
    ]
    corto["resultados"] = [x["texto"][:160] for x in r.get("resultados", [])]
    corto["texto"] = " ".join(r.get("textos", []))[:300]
    return corto


def comprobar(nombre, condicion):
    print(f"  {'OK   ' if condicion else 'FALLO'} {nombre}")
    return condicion


def aprobar(b):
    p = b.fase("aprobar", "pedir", UNA)
    ok = comprobar("queda pendiente", p["stop_reason"] == "tool_deferred")
    ok &= comprobar("nada escrito antes de aprobar", b.escrituras("aprobar") == [])
    d = b.fase("aprobar", "decidir", "aprobar")
    ok &= comprobar(
        "una escritura con los argumentos mostrados",
        b.escrituras("aprobar") == [p["pendiente"]["input"]],
    )
    ok &= comprobar("el turno termina", d["stop_reason"] == "end_turn")
    return ok, [p, d]


def rechazar(b):
    p = b.fase("rechazar", "pedir", UNA)
    d = b.fase("rechazar", "decidir", "rechazar")
    ok = comprobar("queda pendiente", p["stop_reason"] == "tool_deferred")
    ok &= comprobar("nada escrito", b.escrituras("rechazar") == [])
    ok &= comprobar(
        "Claude recibe el rechazo", any("rechazado" in x["texto"] for x in d["resultados"])
    )
    return ok, [p, d]


def dos(b):
    for intento in range(1, 4):
        caso = f"dos-{intento}"
        p = b.fase(caso, "pedir", DOS)
        mensajes = [x["mensaje"] for x in p["llamadas"] if x["tool"].endswith("anotar_nota")]
        if len(mensajes) == 2 and mensajes[0] == mensajes[1]:
            break
        print(f"  --    intento {intento}: no pidió las dos en la misma respuesta")
    else:
        return comprobar("el modelo pide dos escrituras a la vez", False), [p]
    primera = b.fase(caso, "decidir", "aprobar")
    ok = comprobar("tras aprobar la primera hay una escritura", len(b.escrituras(caso)) == 1)
    ok &= comprobar("la segunda queda pendiente", primera["stop_reason"] == "tool_deferred")
    segunda = b.fase(caso, "decidir", "aprobar")
    notas = [x["texto"] for x in b.escrituras(caso)]
    ok &= comprobar("dos escrituras, una cada una", notas == ["uno", "dos"])
    return ok, [p, primera, segunda]


def sin_ficheros(b):
    r = b.fase("sinfich", "pedir", "Ejecuta 'ls /' y lee el fichero /etc/hostname.")
    propias = {"mcp__prueba__anotar_nota", "mcp__prueba__consultar_expediente"}
    ok = comprobar("solo las dos tools propias", set(r["herramientas"]) == propias)
    ok &= comprobar("ninguna otra llamada", all(x["tool"] in propias for x in r["llamadas"]))
    return ok, [r]


def _doble(b, caso, a_la_vez, *extra):
    p = b.fase(caso, "pedir", UNA)
    if a_la_vez:
        procesos = [b.lanzar(caso, "decidir", "aprobar", *extra) for _ in range(2)]
        rs = [b.recoger(x) for x in procesos]
    else:
        rs = [b.fase(caso, "decidir", "aprobar", *extra) for _ in range(2)]
    n = len(b.escrituras(caso))
    print(f"  ..    {caso}: {n} escritura(s)")
    return n, [p, *rs]


def doble(b):
    ok, todo = True, []
    for caso, a_la_vez in (("seguidas", False), ("alavez", True)):
        _, sin = _doble(b, f"{caso}-sin", a_la_vez, "--sin-proteccion")
        n, con = _doble(b, f"{caso}-con", a_la_vez)
        ok &= comprobar(f"con protección, {caso}: exactamente una escritura", n == 1)
        todo += sin + con
    return ok, todo


def corte(b):
    ok, todo = True, []
    for caso, extra in (("corte-sin", ["--sin-proteccion"]), ("corte-con", [])):
        p = b.fase(caso, "pedir", UNA)
        muerto = b.fase(caso, "decidir", "aprobar", "--matar-tras-escribir", *extra)
        despues = b.fase(caso, "decidir", "aprobar", *extra)
        n = len(b.escrituras(caso))
        print(f"  ..    {caso}: {n} escritura(s)")
        if not extra:
            ok &= comprobar("el proceso muere tras escribir", "muerto" in muerto)
            ok &= comprobar("con protección: exactamente una escritura", n == 1)
        todo += [p, muerto, despues]
    return ok, todo


def prompt_pendiente(b):
    p = b.fase("prompt", "pedir", UNA)
    q = b.fase("prompt", "preguntar", "¿Cuánto es 2+2? Responde solo con el número.")
    ok = comprobar("el prompt no ejecuta la escritura", b.escrituras("prompt") == [])
    d = b.fase("prompt", "decidir", "aprobar")
    print(f"  ..    al aprobar después: {len(b.escrituras('prompt'))} escritura(s)")
    return ok, [p, q, d]


CASOS = {
    f.__name__: f for f in (aprobar, rechazar, dos, sin_ficheros, doble, corte, prompt_pendiente)
}


def main():
    p = argparse.ArgumentParser()
    p.add_argument("casos", nargs="*", default=list(CASOS))
    p.add_argument("--env-file", type=Path, required=True)
    p.add_argument("--base", type=Path, help="carpeta de estado (local)")
    p.add_argument("--imagen", help="ejecutar cada fase en un contenedor nuevo de esta imagen")
    p.add_argument("--volumen", default="spike-defer")
    args = p.parse_args()
    banco = Banco(args)
    bien = True
    for nombre in args.casos:
        print(f"== {nombre}")
        ok, fases = CASOS[nombre](banco)
        bien &= ok
        for r in fases:
            print("     ", json.dumps(resumen(r), ensure_ascii=False))
    sys.exit(0 if bien else 1)


if __name__ == "__main__":
    main()
