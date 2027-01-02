from enum import StrEnum


class EventoConsultaOrigen(StrEnum):
    ASISTENTE = "ASISTENTE"
    MANUAL = "MANUAL"

    def __str__(self) -> str:
        return str(self.value)
