from enum import StrEnum


class EventoConsultaAccion(StrEnum):
    ALTA = "ALTA"
    DOCUMENTO_REGISTRADO = "DOCUMENTO_REGISTRADO"
    FASE_AVANZADA = "FASE_AVANZADA"
    FORMULARIO_GUARDADO = "FORMULARIO_GUARDADO"
    INTERESADO_CORREGIDO = "INTERESADO_CORREGIDO"

    def __str__(self) -> str:
        return str(self.value)
