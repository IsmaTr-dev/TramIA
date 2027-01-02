from __future__ import annotations

from collections.abc import Mapping
from typing import TYPE_CHECKING, Any, Self, TypeVar

from attrs import define as _attrs_define
from attrs import field as _attrs_field

if TYPE_CHECKING:
    from ..models.alta_peticion_datos import AltaPeticionDatos
    from ..models.datos_interesado import DatosInteresado
    from ..models.tipo_aportado import TipoAportado


T = TypeVar("T", bound="AltaPeticion")


@_attrs_define
class AltaPeticion:
    """
    Attributes:
        datos (AltaPeticionDatos):
        documentos (list[TipoAportado]):
        interesado (DatosInteresado):
        procedimiento (str):
    """

    datos: AltaPeticionDatos
    documentos: list[TipoAportado]
    interesado: DatosInteresado
    procedimiento: str
    additional_properties: dict[str, Any] = _attrs_field(init=False, factory=dict)

    def to_dict(self) -> dict[str, Any]:
        datos = self.datos.to_dict()

        documentos = []
        for documentos_item_data in self.documentos:
            documentos_item = documentos_item_data.to_dict()
            documentos.append(documentos_item)

        interesado = self.interesado.to_dict()

        procedimiento = self.procedimiento

        field_dict: dict[str, Any] = {}
        field_dict.update(self.additional_properties)
        field_dict.update(
            {
                "datos": datos,
                "documentos": documentos,
                "interesado": interesado,
                "procedimiento": procedimiento,
            }
        )

        return field_dict

    @classmethod
    def from_dict(cls, src_dict: Mapping[str, Any]) -> Self:
        from ..models.alta_peticion_datos import AltaPeticionDatos
        from ..models.datos_interesado import DatosInteresado
        from ..models.tipo_aportado import TipoAportado

        d = dict(src_dict)
        datos = AltaPeticionDatos.from_dict(d.pop("datos"))

        documentos = []
        _documentos = d.pop("documentos")
        for documentos_item_data in _documentos:
            documentos_item = TipoAportado.from_dict(documentos_item_data)

            documentos.append(documentos_item)

        interesado = DatosInteresado.from_dict(d.pop("interesado"))

        procedimiento = d.pop("procedimiento")

        alta_peticion = cls(
            datos=datos,
            documentos=documentos,
            interesado=interesado,
            procedimiento=procedimiento,
        )

        alta_peticion.additional_properties = d
        return alta_peticion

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
