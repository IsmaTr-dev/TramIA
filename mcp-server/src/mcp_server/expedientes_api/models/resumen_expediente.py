from __future__ import annotations

import datetime
from collections.abc import Mapping
from typing import Any, Self, TypeVar
from uuid import UUID

from attrs import define as _attrs_define
from attrs import field as _attrs_field

T = TypeVar("T", bound="ResumenExpediente")


@_attrs_define
class ResumenExpediente:
    """
    Attributes:
        apellidos (str):
        creado_en (datetime.datetime):
        fase (str):
        id (UUID):
        nif (str):
        nombre (str):
        numero (str):
    """

    apellidos: str
    creado_en: datetime.datetime
    fase: str
    id: UUID
    nif: str
    nombre: str
    numero: str
    additional_properties: dict[str, Any] = _attrs_field(init=False, factory=dict)

    def to_dict(self) -> dict[str, Any]:
        apellidos = self.apellidos

        creado_en = self.creado_en.isoformat()

        fase = self.fase

        id = str(self.id)

        nif = self.nif

        nombre = self.nombre

        numero = self.numero

        field_dict: dict[str, Any] = {}
        field_dict.update(self.additional_properties)
        field_dict.update(
            {
                "apellidos": apellidos,
                "creadoEn": creado_en,
                "fase": fase,
                "id": id,
                "nif": nif,
                "nombre": nombre,
                "numero": numero,
            }
        )

        return field_dict

    @classmethod
    def from_dict(cls, src_dict: Mapping[str, Any]) -> Self:
        d = dict(src_dict)
        apellidos = d.pop("apellidos")

        creado_en = datetime.datetime.fromisoformat(d.pop("creadoEn"))

        fase = d.pop("fase")

        id = UUID(d.pop("id"))

        nif = d.pop("nif")

        nombre = d.pop("nombre")

        numero = d.pop("numero")

        resumen_expediente = cls(
            apellidos=apellidos,
            creado_en=creado_en,
            fase=fase,
            id=id,
            nif=nif,
            nombre=nombre,
            numero=numero,
        )

        resumen_expediente.additional_properties = d
        return resumen_expediente

    @property
    def additional_keys(self) -> list[str]:
        return list(self.additional_properties.keys())

    def __getitem__(self, key: str) -> Any:
        return self.additional_properties[key]

    def __setitem__(self, key: str, value: Any) -> None:
        self.additional_properties[key] = value

    def __delitem__(self, key: str) -> None:
        del self.additional_properties[key]

    def __contains__(self, key: str) -> bool:
        return key in self.additional_properties
