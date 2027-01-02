from __future__ import annotations

import datetime
from collections.abc import Mapping
from typing import TYPE_CHECKING, Any, Self, TypeVar
from uuid import UUID

from attrs import define as _attrs_define
from attrs import field as _attrs_field

if TYPE_CHECKING:
    from ..models.datos_interesado import DatosInteresado
    from ..models.documento_aportado import DocumentoAportado
    from ..models.fase_recorrida import FaseRecorrida


T = TypeVar("T", bound="DetalleExpediente")


@_attrs_define
class DetalleExpediente:
    """
    Attributes:
        actualizado_en (datetime.datetime):
        actualizado_por (str):
        creado_en (datetime.datetime):
        creado_por (str):
        documentos (list[DocumentoAportado]):
        fase_actual (str):
        fases (list[FaseRecorrida]):
        id (UUID):
        interesado (DatosInteresado):
        numero (str):
        procedimiento_version_id (UUID):
        version (int):
    """

    actualizado_en: datetime.datetime
    actualizado_por: str
    creado_en: datetime.datetime
    creado_por: str
    documentos: list[DocumentoAportado]
    fase_actual: str
    fases: list[FaseRecorrida]
    id: UUID
    interesado: DatosInteresado
    numero: str
    procedimiento_version_id: UUID
    version: int
    additional_properties: dict[str, Any] = _attrs_field(init=False, factory=dict)

    def to_dict(self) -> dict[str, Any]:
        actualizado_en = self.actualizado_en.isoformat()

        actualizado_por = self.actualizado_por

        creado_en = self.creado_en.isoformat()

        creado_por = self.creado_por

        documentos = []
        for documentos_item_data in self.documentos:
            documentos_item = documentos_item_data.to_dict()
            documentos.append(documentos_item)

        fase_actual = self.fase_actual

        fases = []
        for fases_item_data in self.fases:
            fases_item = fases_item_data.to_dict()
            fases.append(fases_item)

        id = str(self.id)

        interesado = self.interesado.to_dict()

        numero = self.numero

        procedimiento_version_id = str(self.procedimiento_version_id)

        version = self.version

        field_dict: dict[str, Any] = {}
        field_dict.update(self.additional_properties)
        field_dict.update(
            {
                "actualizadoEn": actualizado_en,
                "actualizadoPor": actualizado_por,
                "creadoEn": creado_en,
                "creadoPor": creado_por,
                "documentos": documentos,
                "faseActual": fase_actual,
                "fases": fases,
                "id": id,
                "interesado": interesado,
                "numero": numero,
                "procedimientoVersionId": procedimiento_version_id,
                "version": version,
            }
        )

        return field_dict

    @classmethod
    def from_dict(cls, src_dict: Mapping[str, Any]) -> Self:
        from ..models.datos_interesado import DatosInteresado
        from ..models.documento_aportado import DocumentoAportado
        from ..models.fase_recorrida import FaseRecorrida

        d = dict(src_dict)
        actualizado_en = datetime.datetime.fromisoformat(d.pop("actualizadoEn"))

        actualizado_por = d.pop("actualizadoPor")

        creado_en = datetime.datetime.fromisoformat(d.pop("creadoEn"))

        creado_por = d.pop("creadoPor")

        documentos = []
        _documentos = d.pop("documentos")
        for documentos_item_data in _documentos:
            documentos_item = DocumentoAportado.from_dict(documentos_item_data)

            documentos.append(documentos_item)

        fase_actual = d.pop("faseActual")

        fases = []
        _fases = d.pop("fases")
        for fases_item_data in _fases:
            fases_item = FaseRecorrida.from_dict(fases_item_data)

            fases.append(fases_item)

        id = UUID(d.pop("id"))

        interesado = DatosInteresado.from_dict(d.pop("interesado"))

        numero = d.pop("numero")

        procedimiento_version_id = UUID(d.pop("procedimientoVersionId"))

        version = d.pop("version")

        detalle_expediente = cls(
            actualizado_en=actualizado_en,
            actualizado_por=actualizado_por,
            creado_en=creado_en,
            creado_por=creado_por,
            documentos=documentos,
            fase_actual=fase_actual,
            fases=fases,
            id=id,
            interesado=interesado,
            numero=numero,
            procedimiento_version_id=procedimiento_version_id,
            version=version,
        )

        detalle_expediente.additional_properties = d
        return detalle_expediente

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
