from __future__ import annotations

from collections.abc import Mapping
from typing import TYPE_CHECKING, Any, Self, TypeVar, cast

from attrs import define as _attrs_define
from attrs import field as _attrs_field

if TYPE_CHECKING:
    from ..models.fallo import Fallo


T = TypeVar("T", bound="RequisitosTransicion")


@_attrs_define
class RequisitosTransicion:
    """
    Attributes:
        campos (list[Fallo]):
        documentos (list[str]):
        fase_destino (str):
    """

    campos: list[Fallo]
    documentos: list[str]
    fase_destino: str
    additional_properties: dict[str, Any] = _attrs_field(init=False, factory=dict)

    def to_dict(self) -> dict[str, Any]:
        campos = []
        for campos_item_data in self.campos:
            campos_item = campos_item_data.to_dict()
            campos.append(campos_item)

        documentos = self.documentos

        fase_destino = self.fase_destino

        field_dict: dict[str, Any] = {}
        field_dict.update(self.additional_properties)
        field_dict.update(
            {
                "campos": campos,
                "documentos": documentos,
                "faseDestino": fase_destino,
            }
        )

        return field_dict

    @classmethod
    def from_dict(cls, src_dict: Mapping[str, Any]) -> Self:
        from ..models.fallo import Fallo

        d = dict(src_dict)
        campos = []
        _campos = d.pop("campos")
        for campos_item_data in _campos:
            campos_item = Fallo.from_dict(campos_item_data)

            campos.append(campos_item)

        documentos = cast(list[str], d.pop("documentos"))

        fase_destino = d.pop("faseDestino")

        requisitos_transicion = cls(
            campos=campos,
            documentos=documentos,
            fase_destino=fase_destino,
        )

        requisitos_transicion.additional_properties = d
        return requisitos_transicion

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
