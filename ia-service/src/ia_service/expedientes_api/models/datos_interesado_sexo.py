from enum import StrEnum


class DatosInteresadoSexo(StrEnum):
    HOMBRE = "HOMBRE"
    MUJER = "MUJER"

    def __str__(self) -> str:
        return str(self.value)
