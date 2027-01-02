from __future__ import annotations

from collections.abc import Mapping
from typing import TYPE_CHECKING, Any, Self, TypeVar

from attrs import define as _attrs_define
from attrs import field as _attrs_field

if TYPE_CHECKING:
    from ..models.resumen_expediente import ResumenExpediente


T = TypeVar("T", bound="PaginaExpedientes")


@_attrs_define
class PaginaExpedientes:
    """
    Attributes:
        contenido (list[ResumenExpediente]):
        page (int):
        size (int):
        total (int):
    """

    contenido: list[ResumenExpediente]
    page: int
    size: int
    total: int
    additional_properties: dict[str, Any] = _attrs_field(init=False, factory=dict)

    def to_dict(self) -> dict[str, Any]:
        contenido = []
        for contenido_item_data in self.contenido:
            contenido_item = contenido_item_data.to_dict()
            contenido.append(contenido_item)

        page = self.page

        size = self.size

        total = self.total

        field_dict: dict[str, Any] = {}
        field_dict.update(self.additional_properties)
        field_dict.update(
            {
                "contenido": contenido,
                "page": page,
                "size": size,
                "total": total,
            }
        )

        return field_dict

    @classmethod
    def from_dict(cls, src_dict: Mapping[str, Any]) -> Self:
        from ..models.resumen_expediente import ResumenExpediente

        d = dict(src_dict)
        contenido = []
        _contenido = d.pop("contenido")
        for contenido_item_data in _contenido:
            contenido_item = ResumenExpediente.from_dict(contenido_item_data)

            contenido.append(contenido_item)

        page = d.pop("page")

        size = d.pop("size")

        total = d.pop("total")

        pagina_expedientes = cls(
            contenido=contenido,
            page=page,
            size=size,
            total=total,
        )

        pagina_expedientes.additional_properties = d
        return pagina_expedientes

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
