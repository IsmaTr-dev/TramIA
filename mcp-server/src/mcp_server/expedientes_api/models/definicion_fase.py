from __future__ import annotations

from collections.abc import Mapping
from typing import TYPE_CHECKING, Any, Self, TypeVar, cast

from attrs import define as _attrs_define
from attrs import field as _attrs_field

from ..types import UNSET, Unset

if TYPE_CHECKING:
    from ..models.definicion_fase_formulario_type_0 import DefinicionFaseFormularioType0


T = TypeVar("T", bound="DefinicionFase")


@_attrs_define
class DefinicionFase:
    """
    Attributes:
        codigo (str):
        documentos_permitidos (list[str]):
        nombre (str):
        orden (int):
        formulario (DefinicionFaseFormularioType0 | None | Unset):
    """

    codigo: str
    documentos_permitidos: list[str]
    nombre: str
    orden: int
    formulario: DefinicionFaseFormularioType0 | None | Unset = UNSET
    additional_properties: dict[str, Any] = _attrs_field(init=False, factory=dict)

    def to_dict(self) -> dict[str, Any]:
        from ..models.definicion_fase_formulario_type_0 import (
            DefinicionFaseFormularioType0,
        )

        codigo = self.codigo

        documentos_permitidos = self.documentos_permitidos

        nombre = self.nombre

        orden = self.orden

        formulario: dict[str, Any] | None | Unset
        if isinstance(self.formulario, Unset):
            formulario = UNSET
        elif isinstance(self.formulario, DefinicionFaseFormularioType0):
            formulario = self.formulario.to_dict()
        else:
            formulario = self.formulario

        field_dict: dict[str, Any] = {}
        field_dict.update(self.additional_properties)
        field_dict.update(
            {
                "codigo": codigo,
                "documentosPermitidos": documentos_permitidos,
                "nombre": nombre,
                "orden": orden,
            }
        )
        if formulario is not UNSET:
            field_dict["formulario"] = formulario

        return field_dict

    @classmethod
    def from_dict(cls, src_dict: Mapping[str, Any]) -> Self:
        from ..models.definicion_fase_formulario_type_0 import (
            DefinicionFaseFormularioType0,
        )

        d = dict(src_dict)
        codigo = d.pop("codigo")

        documentos_permitidos = cast(list[str], d.pop("documentosPermitidos"))

        nombre = d.pop("nombre")

        orden = d.pop("orden")

        def _parse_formulario(
            data: object,
        ) -> DefinicionFaseFormularioType0 | None | Unset:
            if data is None:
                return data
            if isinstance(data, Unset):
                return data
            try:
                if not isinstance(data, dict):
                    raise TypeError()
                formulario_type_0 = DefinicionFaseFormularioType0.from_dict(data)

                return formulario_type_0
            except (TypeError, ValueError, AttributeError, KeyError):
                pass
            return cast(DefinicionFaseFormularioType0 | None | Unset, data)

        formulario = _parse_formulario(d.pop("formulario", UNSET))

        definicion_fase = cls(
            codigo=codigo,
            documentos_permitidos=documentos_permitidos,
            nombre=nombre,
            orden=orden,
            formulario=formulario,
        )

        definicion_fase.additional_properties = d
        return definicion_fase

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
