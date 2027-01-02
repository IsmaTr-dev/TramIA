from __future__ import annotations

from collections.abc import Mapping
from typing import Any, Self, TypeVar
from uuid import UUID

from attrs import define as _attrs_define
from attrs import field as _attrs_field

T = TypeVar("T", bound="ProvinciaCatalogo")


@_attrs_define
class ProvinciaCatalogo:
    """
    Attributes:
        codigo (str):
        id (UUID):
        nombre (str):
    """

    codigo: str
    id: UUID
    nombre: str
    additional_properties: dict[str, Any] = _attrs_field(init=False, factory=dict)

    def to_dict(self) -> dict[str, Any]:
        codigo = self.codigo

        id = str(self.id)

        nombre = self.nombre

        field_dict: dict[str, Any] = {}
        field_dict.update(self.additional_properties)
        field_dict.update(
            {
                "codigo": codigo,
                "id": id,
                "nombre": nombre,
            }
        )

        return field_dict

    @classmethod
    def from_dict(cls, src_dict: Mapping[str, Any]) -> Self:
        d = dict(src_dict)
        codigo = d.pop("codigo")

        id = UUID(d.pop("id"))

        nombre = d.pop("nombre")

        provincia_catalogo = cls(
            codigo=codigo,
            id=id,
            nombre=nombre,
        )

        provincia_catalogo.additional_properties = d
        return provincia_catalogo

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
