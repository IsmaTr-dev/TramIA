from __future__ import annotations

from collections.abc import Mapping
from typing import TYPE_CHECKING, Any, Self, TypeVar, cast

from attrs import define as _attrs_define
from attrs import field as _attrs_field

from ..models.problema_codigo import ProblemaCodigo
from ..types import UNSET, Unset

if TYPE_CHECKING:
    from ..models.fallo import Fallo


T = TypeVar("T", bound="Problema")


@_attrs_define
class Problema:
    """
    Attributes:
        campos (list[Fallo]):
        codigo (ProblemaCodigo):
        detail (str):
        documentos (list[str]):
        status (int):
        title (str):
        instance (str | Unset):
        type_ (str | Unset):
    """

    campos: list[Fallo]
    codigo: ProblemaCodigo
    detail: str
    documentos: list[str]
    status: int
    title: str
    instance: str | Unset = UNSET
    type_: str | Unset = UNSET
    additional_properties: dict[str, Any] = _attrs_field(init=False, factory=dict)

    def to_dict(self) -> dict[str, Any]:
        campos = []
        for campos_item_data in self.campos:
            campos_item = campos_item_data.to_dict()
            campos.append(campos_item)

        codigo = self.codigo.value

        detail = self.detail

        documentos = self.documentos

        status = self.status

        title = self.title

        instance = self.instance

        type_ = self.type_

        field_dict: dict[str, Any] = {}
        field_dict.update(self.additional_properties)
        field_dict.update(
            {
                "campos": campos,
                "codigo": codigo,
                "detail": detail,
                "documentos": documentos,
                "status": status,
                "title": title,
            }
        )
        if instance is not UNSET:
            field_dict["instance"] = instance
        if type_ is not UNSET:
            field_dict["type"] = type_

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

        codigo = ProblemaCodigo(d.pop("codigo"))

        detail = d.pop("detail")

        documentos = cast(list[str], d.pop("documentos"))

        status = d.pop("status")

        title = d.pop("title")

        instance = d.pop("instance", UNSET)

        type_ = d.pop("type", UNSET)

        problema = cls(
            campos=campos,
            codigo=codigo,
            detail=detail,
            documentos=documentos,
            status=status,
            title=title,
            instance=instance,
            type_=type_,
        )

        problema.additional_properties = d
        return problema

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
