from __future__ import annotations

import json
from collections.abc import Mapping
from io import BytesIO
from typing import TYPE_CHECKING, Any, Self, TypeVar

from attrs import define as _attrs_define
from attrs import field as _attrs_field

from .. import types
from ..types import UNSET, File, FileTypes, Unset

if TYPE_CHECKING:
    from ..models.alta_peticion import AltaPeticion


T = TypeVar("T", bound="CrearExpedienteBody")


@_attrs_define
class CrearExpedienteBody:
    """
    Attributes:
        alta (AltaPeticion):
        ficheros (list[File] | Unset):
    """

    alta: AltaPeticion
    ficheros: list[File] | Unset = UNSET
    additional_properties: dict[str, Any] = _attrs_field(init=False, factory=dict)

    def to_dict(self) -> dict[str, Any]:
        alta = self.alta.to_dict()

        ficheros: list[FileTypes] | Unset = UNSET
        if not isinstance(self.ficheros, Unset):
            ficheros = []
            for ficheros_item_data in self.ficheros:
                ficheros_item = ficheros_item_data.to_tuple()

                ficheros.append(ficheros_item)

        field_dict: dict[str, Any] = {}
        field_dict.update(self.additional_properties)
        field_dict.update(
            {
                "alta": alta,
            }
        )
        if ficheros is not UNSET:
            field_dict["ficheros"] = ficheros

        return field_dict

    def to_multipart(self) -> types.RequestFiles:
        files: types.RequestFiles = []

        files.append(
            (
                "alta",
                (None, json.dumps(self.alta.to_dict()).encode(), "application/json"),
            )
        )

        if not isinstance(self.ficheros, Unset):
            for ficheros_item_element in self.ficheros:
                files.append(("ficheros", ficheros_item_element.to_tuple()))

        for prop_name, prop in self.additional_properties.items():
            files.append((prop_name, (None, str(prop).encode(), "text/plain")))

        return files

    @classmethod
    def from_dict(cls, src_dict: Mapping[str, Any]) -> Self:
        from ..models.alta_peticion import AltaPeticion

        d = dict(src_dict)
        alta = AltaPeticion.from_dict(d.pop("alta"))

        _ficheros = d.pop("ficheros", UNSET)
        ficheros: list[File] | Unset = UNSET
        if _ficheros is not UNSET:
            ficheros = []
            for ficheros_item_data in _ficheros:
                ficheros_item = File(payload=BytesIO(ficheros_item_data))

                ficheros.append(ficheros_item)

        crear_expediente_body = cls(
            alta=alta,
            ficheros=ficheros,
        )

        crear_expediente_body.additional_properties = d
        return crear_expediente_body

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
