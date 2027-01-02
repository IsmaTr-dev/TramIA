from __future__ import annotations

from collections.abc import Mapping
from typing import TYPE_CHECKING, Any, Self, TypeVar
from uuid import UUID

from attrs import define as _attrs_define
from attrs import field as _attrs_field

if TYPE_CHECKING:
    from ..models.definicion_fase import DefinicionFase
    from ..models.definicion_tipo_documento import DefinicionTipoDocumento
    from ..models.definicion_transicion import DefinicionTransicion


T = TypeVar("T", bound="DefinicionProcedimiento")


@_attrs_define
class DefinicionProcedimiento:
    """
    Attributes:
        codigo (str):
        fases (list[DefinicionFase]):
        nombre (str):
        tipos_documento (list[DefinicionTipoDocumento]):
        transiciones (list[DefinicionTransicion]):
        version (int):
        version_id (UUID):
    """

    codigo: str
    fases: list[DefinicionFase]
    nombre: str
    tipos_documento: list[DefinicionTipoDocumento]
    transiciones: list[DefinicionTransicion]
    version: int
    version_id: UUID
    additional_properties: dict[str, Any] = _attrs_field(init=False, factory=dict)

    def to_dict(self) -> dict[str, Any]:
        codigo = self.codigo

        fases = []
        for fases_item_data in self.fases:
            fases_item = fases_item_data.to_dict()
            fases.append(fases_item)

        nombre = self.nombre

        tipos_documento = []
        for tipos_documento_item_data in self.tipos_documento:
            tipos_documento_item = tipos_documento_item_data.to_dict()
            tipos_documento.append(tipos_documento_item)

        transiciones = []
        for transiciones_item_data in self.transiciones:
            transiciones_item = transiciones_item_data.to_dict()
            transiciones.append(transiciones_item)

        version = self.version

        version_id = str(self.version_id)

        field_dict: dict[str, Any] = {}
        field_dict.update(self.additional_properties)
        field_dict.update(
            {
                "codigo": codigo,
                "fases": fases,
                "nombre": nombre,
                "tiposDocumento": tipos_documento,
                "transiciones": transiciones,
                "version": version,
                "versionId": version_id,
            }
        )

        return field_dict

    @classmethod
    def from_dict(cls, src_dict: Mapping[str, Any]) -> Self:
        from ..models.definicion_fase import DefinicionFase
        from ..models.definicion_tipo_documento import DefinicionTipoDocumento
        from ..models.definicion_transicion import DefinicionTransicion

        d = dict(src_dict)
        codigo = d.pop("codigo")

        fases = []
        _fases = d.pop("fases")
        for fases_item_data in _fases:
            fases_item = DefinicionFase.from_dict(fases_item_data)

            fases.append(fases_item)

        nombre = d.pop("nombre")

        tipos_documento = []
        _tipos_documento = d.pop("tiposDocumento")
        for tipos_documento_item_data in _tipos_documento:
            tipos_documento_item = DefinicionTipoDocumento.from_dict(
                tipos_documento_item_data
            )

            tipos_documento.append(tipos_documento_item)

        transiciones = []
        _transiciones = d.pop("transiciones")
        for transiciones_item_data in _transiciones:
            transiciones_item = DefinicionTransicion.from_dict(transiciones_item_data)

            transiciones.append(transiciones_item)

        version = d.pop("version")

        version_id = UUID(d.pop("versionId"))

        definicion_procedimiento = cls(
            codigo=codigo,
            fases=fases,
            nombre=nombre,
            tipos_documento=tipos_documento,
            transiciones=transiciones,
            version=version,
            version_id=version_id,
        )

        definicion_procedimiento.additional_properties = d
        return definicion_procedimiento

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
