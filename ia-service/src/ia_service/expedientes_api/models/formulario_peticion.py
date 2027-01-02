from __future__ import annotations

from collections.abc import Mapping
from typing import TYPE_CHECKING, Any, Self, TypeVar

from attrs import define as _attrs_define
from attrs import field as _attrs_field

if TYPE_CHECKING:
    from ..models.formulario_peticion_datos import FormularioPeticionDatos


T = TypeVar("T", bound="FormularioPeticion")


@_attrs_define
class FormularioPeticion:
    """
    Attributes:
        datos (FormularioPeticionDatos):
        version (int):
    """

    datos: FormularioPeticionDatos
    version: int
    additional_properties: dict[str, Any] = _attrs_field(init=False, factory=dict)

    def to_dict(self) -> dict[str, Any]:
        datos = self.datos.to_dict()

        version = self.version

        field_dict: dict[str, Any] = {}
        field_dict.update(self.additional_properties)
        field_dict.update(
            {
                "datos": datos,
                "version": version,
            }
        )

        return field_dict

    @classmethod
    def from_dict(cls, src_dict: Mapping[str, Any]) -> Self:
        from ..models.formulario_peticion_datos import FormularioPeticionDatos

        d = dict(src_dict)
        datos = FormularioPeticionDatos.from_dict(d.pop("datos"))

        version = d.pop("version")

        formulario_peticion = cls(
            datos=datos,
            version=version,
        )

        formulario_peticion.additional_properties = d
        return formulario_peticion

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
