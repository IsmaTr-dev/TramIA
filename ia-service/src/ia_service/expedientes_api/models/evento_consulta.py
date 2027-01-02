from __future__ import annotations

import datetime
from collections.abc import Mapping
from typing import TYPE_CHECKING, Any, Self, TypeVar, cast
from uuid import UUID

from attrs import define as _attrs_define
from attrs import field as _attrs_field

from ..models.evento_consulta_accion import EventoConsultaAccion
from ..models.evento_consulta_origen import EventoConsultaOrigen
from ..types import UNSET, Unset

if TYPE_CHECKING:
    from ..models.evento_consulta_antes_type_0 import EventoConsultaAntesType0
    from ..models.evento_consulta_despues_type_0 import EventoConsultaDespuesType0


T = TypeVar("T", bound="EventoConsulta")


@_attrs_define
class EventoConsulta:
    """
    Attributes:
        accion (EventoConsultaAccion):
        creado_en (datetime.datetime):
        id (UUID):
        origen (EventoConsultaOrigen):
        usuario (str):
        antes (EventoConsultaAntesType0 | None | Unset):
        aprobacion_id (None | Unset | UUID):
        despues (EventoConsultaDespuesType0 | None | Unset):
    """

    accion: EventoConsultaAccion
    creado_en: datetime.datetime
    id: UUID
    origen: EventoConsultaOrigen
    usuario: str
    antes: EventoConsultaAntesType0 | None | Unset = UNSET
    aprobacion_id: None | Unset | UUID = UNSET
    despues: EventoConsultaDespuesType0 | None | Unset = UNSET
    additional_properties: dict[str, Any] = _attrs_field(init=False, factory=dict)

    def to_dict(self) -> dict[str, Any]:
        from ..models.evento_consulta_antes_type_0 import EventoConsultaAntesType0
        from ..models.evento_consulta_despues_type_0 import EventoConsultaDespuesType0

        accion = self.accion.value

        creado_en = self.creado_en.isoformat()

        id = str(self.id)

        origen = self.origen.value

        usuario = self.usuario

        antes: dict[str, Any] | None | Unset
        if isinstance(self.antes, Unset):
            antes = UNSET
        elif isinstance(self.antes, EventoConsultaAntesType0):
            antes = self.antes.to_dict()
        else:
            antes = self.antes

        aprobacion_id: None | str | Unset
        if isinstance(self.aprobacion_id, Unset):
            aprobacion_id = UNSET
        elif isinstance(self.aprobacion_id, UUID):
            aprobacion_id = str(self.aprobacion_id)
        else:
            aprobacion_id = self.aprobacion_id

        despues: dict[str, Any] | None | Unset
        if isinstance(self.despues, Unset):
            despues = UNSET
        elif isinstance(self.despues, EventoConsultaDespuesType0):
            despues = self.despues.to_dict()
        else:
            despues = self.despues

        field_dict: dict[str, Any] = {}
        field_dict.update(self.additional_properties)
        field_dict.update(
            {
                "accion": accion,
                "creadoEn": creado_en,
                "id": id,
                "origen": origen,
                "usuario": usuario,
            }
        )
        if antes is not UNSET:
            field_dict["antes"] = antes
        if aprobacion_id is not UNSET:
            field_dict["aprobacionId"] = aprobacion_id
        if despues is not UNSET:
            field_dict["despues"] = despues

        return field_dict

    @classmethod
    def from_dict(cls, src_dict: Mapping[str, Any]) -> Self:
        from ..models.evento_consulta_antes_type_0 import EventoConsultaAntesType0
        from ..models.evento_consulta_despues_type_0 import EventoConsultaDespuesType0

        d = dict(src_dict)
        accion = EventoConsultaAccion(d.pop("accion"))

        creado_en = datetime.datetime.fromisoformat(d.pop("creadoEn"))

        id = UUID(d.pop("id"))

        origen = EventoConsultaOrigen(d.pop("origen"))

        usuario = d.pop("usuario")

        def _parse_antes(data: object) -> EventoConsultaAntesType0 | None | Unset:
            if data is None:
                return data
            if isinstance(data, Unset):
                return data
            try:
                if not isinstance(data, dict):
                    raise TypeError()
                antes_type_0 = EventoConsultaAntesType0.from_dict(data)

                return antes_type_0
            except (TypeError, ValueError, AttributeError, KeyError):
                pass
            return cast(EventoConsultaAntesType0 | None | Unset, data)

        antes = _parse_antes(d.pop("antes", UNSET))

        def _parse_aprobacion_id(data: object) -> None | Unset | UUID:
            if data is None:
                return data
            if isinstance(data, Unset):
                return data
            try:
                if not isinstance(data, str):
                    raise TypeError()
                aprobacion_id_type_0 = UUID(data)

                return aprobacion_id_type_0
            except (TypeError, ValueError, AttributeError, KeyError):
                pass
            return cast(None | Unset | UUID, data)

        aprobacion_id = _parse_aprobacion_id(d.pop("aprobacionId", UNSET))

        def _parse_despues(data: object) -> EventoConsultaDespuesType0 | None | Unset:
            if data is None:
                return data
            if isinstance(data, Unset):
                return data
            try:
                if not isinstance(data, dict):
                    raise TypeError()
                despues_type_0 = EventoConsultaDespuesType0.from_dict(data)

                return despues_type_0
            except (TypeError, ValueError, AttributeError, KeyError):
                pass
            return cast(EventoConsultaDespuesType0 | None | Unset, data)

        despues = _parse_despues(d.pop("despues", UNSET))

        evento_consulta = cls(
            accion=accion,
            creado_en=creado_en,
            id=id,
            origen=origen,
            usuario=usuario,
            antes=antes,
            aprobacion_id=aprobacion_id,
            despues=despues,
        )

        evento_consulta.additional_properties = d
        return evento_consulta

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
