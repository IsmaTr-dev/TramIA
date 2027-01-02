from __future__ import annotations

from collections.abc import Mapping
from io import BytesIO
from typing import Any, Self, TypeVar

from attrs import define as _attrs_define
from attrs import field as _attrs_field

from .. import types
from ..types import File

T = TypeVar("T", bound="DocumentoPeticion")


@_attrs_define
class DocumentoPeticion:
    """
    Attributes:
        fichero (File):
        tipo (str):
        version (int):
    """

    fichero: File
    tipo: str
    version: int
    additional_properties: dict[str, Any] = _attrs_field(init=False, factory=dict)

    def to_dict(self) -> dict[str, Any]:
        fichero = self.fichero.to_tuple()

        tipo = self.tipo

        version = self.version

        field_dict: dict[str, Any] = {}
        field_dict.update(self.additional_properties)
        field_dict.update(
            {
                "fichero": fichero,
                "tipo": tipo,
                "version": version,
            }
        )

        return field_dict

    def to_multipart(self) -> types.RequestFiles:
        files: types.RequestFiles = []

        files.append(("fichero", self.fichero.to_tuple()))

        files.append(("tipo", (None, str(self.tipo).encode(), "text/plain")))

        files.append(("version", (None, str(self.version).encode(), "text/plain")))

        for prop_name, prop in self.additional_properties.items():
            files.append((prop_name, (None, str(prop).encode(), "text/plain")))

        return files

    @classmethod
    def from_dict(cls, src_dict: Mapping[str, Any]) -> Self:
        d = dict(src_dict)
        fichero = File(payload=BytesIO(d.pop("fichero")))

        tipo = d.pop("tipo")

        version = d.pop("version")

        documento_peticion = cls(
            fichero=fichero,
            tipo=tipo,
            version=version,
        )

        documento_peticion.additional_properties = d
        return documento_peticion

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
