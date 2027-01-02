from __future__ import annotations

import datetime
from collections.abc import Mapping
from typing import TYPE_CHECKING, Any, Self, TypeVar, cast

from attrs import define as _attrs_define
from attrs import field as _attrs_field

from ..types import UNSET, Unset

if TYPE_CHECKING:
    from ..models.fase_recorrida_datos import FaseRecorridaDatos


T = TypeVar("T", bound="FaseRecorrida")


@_attrs_define
class FaseRecorrida:
    """
    Attributes:
        codigo (str):
        datos (FaseRecorridaDatos):
        entrada_en (datetime.datetime):
        cerrada_en (datetime.datetime | None | Unset):
        cerrada_por (None | str | Unset):
    """

    codigo: str
    datos: FaseRecorridaDatos
    entrada_en: datetime.datetime
    cerrada_en: datetime.datetime | None | Unset = UNSET
    cerrada_por: None | str | Unset = UNSET
    additional_properties: dict[str, Any] = _attrs_field(init=False, factory=dict)

    def to_dict(self) -> dict[str, Any]:
        codigo = self.codigo

        datos = self.datos.to_dict()

        entrada_en = self.entrada_en.isoformat()

        cerrada_en: None | str | Unset
        if isinstance(self.cerrada_en, Unset):
            cerrada_en = UNSET
        elif isinstance(self.cerrada_en, datetime.datetime):
            cerrada_en = self.cerrada_en.isoformat()
        else:
            cerrada_en = self.cerrada_en

        cerrada_por: None | str | Unset
        if isinstance(self.cerrada_por, Unset):
            cerrada_por = UNSET
        else:
            cerrada_por = self.cerrada_por

        field_dict: dict[str, Any] = {}
        field_dict.update(self.additional_properties)
        field_dict.update(
            {
                "codigo": codigo,
                "datos": datos,
                "entradaEn": entrada_en,
            }
        )
        if cerrada_en is not UNSET:
            field_dict["cerradaEn"] = cerrada_en
        if cerrada_por is not UNSET:
            field_dict["cerradaPor"] = cerrada_por

        return field_dict

    @classmethod
    def from_dict(cls, src_dict: Mapping[str, Any]) -> Self:
        from ..models.fase_recorrida_datos import FaseRecorridaDatos

        d = dict(src_dict)
        codigo = d.pop("codigo")

        datos = FaseRecorridaDatos.from_dict(d.pop("datos"))

        entrada_en = datetime.datetime.fromisoformat(d.pop("entradaEn"))

        def _parse_cerrada_en(data: object) -> datetime.datetime | None | Unset:
            if data is None:
                return data
            if isinstance(data, Unset):
                return data
            try:
                if not isinstance(data, str):
                    raise TypeError()
                cerrada_en_type_0 = datetime.datetime.fromisoformat(data)

                return cerrada_en_type_0
            except (TypeError, ValueError, AttributeError, KeyError):
                pass
            return cast(datetime.datetime | None | Unset, data)

        cerrada_en = _parse_cerrada_en(d.pop("cerradaEn", UNSET))

        def _parse_cerrada_por(data: object) -> None | str | Unset:
            if data is None:
                return data
            if isinstance(data, Unset):
                return data
            return cast(None | str | Unset, data)

        cerrada_por = _parse_cerrada_por(d.pop("cerradaPor", UNSET))

        fase_recorrida = cls(
            codigo=codigo,
            datos=datos,
            entrada_en=entrada_en,
            cerrada_en=cerrada_en,
            cerrada_por=cerrada_por,
        )

        fase_recorrida.additional_properties = d
        return fase_recorrida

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
