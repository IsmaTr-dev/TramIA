from __future__ import annotations

from collections.abc import Mapping
from typing import Any, Self, TypeVar, cast

from attrs import define as _attrs_define
from attrs import field as _attrs_field

T = TypeVar("T", bound="DefinicionTransicion")


@_attrs_define
class DefinicionTransicion:
    """
    Attributes:
        destino (str):
        documentos_requeridos (list[str]):
        exige_formulario (bool):
        origen (str):
    """

    destino: str
    documentos_requeridos: list[str]
    exige_formulario: bool
    origen: str
    additional_properties: dict[str, Any] = _attrs_field(init=False, factory=dict)

    def to_dict(self) -> dict[str, Any]:
        destino = self.destino

        documentos_requeridos = self.documentos_requeridos

        exige_formulario = self.exige_formulario

        origen = self.origen

        field_dict: dict[str, Any] = {}
        field_dict.update(self.additional_properties)
        field_dict.update(
            {
                "destino": destino,
                "documentosRequeridos": documentos_requeridos,
                "exigeFormulario": exige_formulario,
                "origen": origen,
            }
        )

        return field_dict

    @classmethod
    def from_dict(cls, src_dict: Mapping[str, Any]) -> Self:
        d = dict(src_dict)
        destino = d.pop("destino")

        documentos_requeridos = cast(list[str], d.pop("documentosRequeridos"))

        exige_formulario = d.pop("exigeFormulario")

        origen = d.pop("origen")

        definicion_transicion = cls(
            destino=destino,
            documentos_requeridos=documentos_requeridos,
            exige_formulario=exige_formulario,
            origen=origen,
        )

        definicion_transicion.additional_properties = d
        return definicion_transicion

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
