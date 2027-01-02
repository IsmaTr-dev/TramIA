from __future__ import annotations

import datetime
from collections.abc import Mapping
from typing import Any, Self, TypeVar
from uuid import UUID

from attrs import define as _attrs_define
from attrs import field as _attrs_field

T = TypeVar("T", bound="DocumentoAportado")


@_attrs_define
class DocumentoAportado:
    """
    Attributes:
        fase (str):
        id (UUID):
        nombre (str):
        sha256 (str):
        subido_en (datetime.datetime):
        subido_por (str):
        tamano_bytes (int):
        tipo (str):
        tipo_mime (str):
    """

    fase: str
    id: UUID
    nombre: str
    sha256: str
    subido_en: datetime.datetime
    subido_por: str
    tamano_bytes: int
    tipo: str
    tipo_mime: str
    additional_properties: dict[str, Any] = _attrs_field(init=False, factory=dict)

    def to_dict(self) -> dict[str, Any]:
        fase = self.fase

        id = str(self.id)

        nombre = self.nombre

        sha256 = self.sha256

        subido_en = self.subido_en.isoformat()

        subido_por = self.subido_por

        tamano_bytes = self.tamano_bytes

        tipo = self.tipo

        tipo_mime = self.tipo_mime

        field_dict: dict[str, Any] = {}
        field_dict.update(self.additional_properties)
        field_dict.update(
            {
                "fase": fase,
                "id": id,
                "nombre": nombre,
                "sha256": sha256,
                "subidoEn": subido_en,
                "subidoPor": subido_por,
                "tamanoBytes": tamano_bytes,
                "tipo": tipo,
                "tipoMime": tipo_mime,
            }
        )

        return field_dict

    @classmethod
    def from_dict(cls, src_dict: Mapping[str, Any]) -> Self:
        d = dict(src_dict)
        fase = d.pop("fase")

        id = UUID(d.pop("id"))

        nombre = d.pop("nombre")

        sha256 = d.pop("sha256")

        subido_en = datetime.datetime.fromisoformat(d.pop("subidoEn"))

        subido_por = d.pop("subidoPor")

        tamano_bytes = d.pop("tamanoBytes")

        tipo = d.pop("tipo")

        tipo_mime = d.pop("tipoMime")

        documento_aportado = cls(
            fase=fase,
            id=id,
            nombre=nombre,
            sha256=sha256,
            subido_en=subido_en,
            subido_por=subido_por,
            tamano_bytes=tamano_bytes,
            tipo=tipo,
            tipo_mime=tipo_mime,
        )

        documento_aportado.additional_properties = d
        return documento_aportado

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
