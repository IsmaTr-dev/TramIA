from __future__ import annotations

from collections.abc import Mapping
from typing import Any, Self, TypeVar, cast
from uuid import UUID

from attrs import define as _attrs_define
from attrs import field as _attrs_field

from ..types import UNSET, Unset

T = TypeVar("T", bound="ResultadoOperacion")


@_attrs_define
class ResultadoOperacion:
    """
    Attributes:
        expediente_id (UUID):
        fase (str):
        numero (str):
        version (int):
        documento_id (None | Unset | UUID):
    """

    expediente_id: UUID
    fase: str
    numero: str
    version: int
    documento_id: None | Unset | UUID = UNSET
    additional_properties: dict[str, Any] = _attrs_field(init=False, factory=dict)

    def to_dict(self) -> dict[str, Any]:
        expediente_id = str(self.expediente_id)

        fase = self.fase

        numero = self.numero

        version = self.version

        documento_id: None | str | Unset
        if isinstance(self.documento_id, Unset):
            documento_id = UNSET
        elif isinstance(self.documento_id, UUID):
            documento_id = str(self.documento_id)
        else:
            documento_id = self.documento_id

        field_dict: dict[str, Any] = {}
        field_dict.update(self.additional_properties)
        field_dict.update(
            {
                "expedienteId": expediente_id,
                "fase": fase,
                "numero": numero,
                "version": version,
            }
        )
        if documento_id is not UNSET:
            field_dict["documentoId"] = documento_id

        return field_dict

    @classmethod
    def from_dict(cls, src_dict: Mapping[str, Any]) -> Self:
        d = dict(src_dict)
        expediente_id = UUID(d.pop("expedienteId"))

        fase = d.pop("fase")

        numero = d.pop("numero")

        version = d.pop("version")

        def _parse_documento_id(data: object) -> None | Unset | UUID:
            if data is None:
                return data
            if isinstance(data, Unset):
                return data
            try:
                if not isinstance(data, str):
                    raise TypeError()
                documento_id_type_0 = UUID(data)

                return documento_id_type_0
            except (TypeError, ValueError, AttributeError, KeyError):
                pass
            return cast(None | Unset | UUID, data)

        documento_id = _parse_documento_id(d.pop("documentoId", UNSET))

        resultado_operacion = cls(
            expediente_id=expediente_id,
            fase=fase,
            numero=numero,
            version=version,
            documento_id=documento_id,
        )

        resultado_operacion.additional_properties = d
        return resultado_operacion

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
