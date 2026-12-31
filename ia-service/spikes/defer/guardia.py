"""Decisión del hook PreToolUse y presupuesto. Sin SDK: se prueba sin coste."""

import fcntl
import json
from collections.abc import Callable
from pathlib import Path

SERVIDOR = "prueba"
LECTURA = f"mcp__{SERVIDOR}__consultar_expediente"
ESCRITURA = f"mcp__{SERVIDOR}__anotar_nota"


def decidir(
    herramienta: str,
    entrada: dict,
    tool_use_id: str,
    decision: dict | None,
    reservar: Callable[[str], bool],
) -> tuple[str, str]:
    if herramienta == LECTURA:
        return "allow", "lectura"
    if herramienta != ESCRITURA:
        return "deny", "herramienta no permitida"
    if decision is None:
        return "defer", "pendiente de aprobación"
    if not decision["aprobada"]:
        return "deny", "El usuario ha rechazado esta escritura."
    if entrada != decision["entrada"]:
        return "deny", "Los argumentos no coinciden con los aprobados."
    if not reservar(tool_use_id):
        return "deny", "Esta aprobación ya se ha usado."
    return "allow", "aprobada"


class Presupuesto:
    """Guarda el último coste de cada sesión: al reanudar, el SDK ya devuelve el acumulado."""

    def __init__(self, ruta: Path, tope: float):
        self.ruta = ruta
        self.tope = tope

    def _leer(self) -> dict:
        return json.loads(self.ruta.read_text()) if self.ruta.exists() else {}

    def total(self) -> float:
        return sum(self._leer().values())

    def comprobar(self, margen: float) -> None:
        if self.total() + margen > self.tope:
            raise RuntimeError(f"Presupuesto agotado: {self.total():.4f} de {self.tope} USD")

    def registrar(self, session_id: str, coste: float) -> None:
        self.ruta.parent.mkdir(parents=True, exist_ok=True)
        with open(self.ruta.with_suffix(".lock"), "w") as cerrojo:
            fcntl.flock(cerrojo, fcntl.LOCK_EX)
            sesiones = self._leer()
            sesiones[session_id] = max(coste, sesiones.get(session_id, 0.0))
            self.ruta.write_text(json.dumps(sesiones))
