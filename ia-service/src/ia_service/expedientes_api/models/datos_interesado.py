from __future__ import annotations

from collections.abc import Mapping
from typing import Any, Self, TypeVar, cast
from uuid import UUID

from attrs import define as _attrs_define
from attrs import field as _attrs_field

from ..models.datos_interesado_sexo import DatosInteresadoSexo
from ..types import UNSET, Unset

T = TypeVar("T", bound="DatosInteresado")


@_attrs_define
class DatosInteresado:
    """
    Attributes:
        apellidos (str):
        calle (str):
        codigo_postal (str):
        email (str):
        municipio (str):
        nif (str):
        nombre (str):
        numero (str):
        provincia_id (UUID):
        sexo (DatosInteresadoSexo):
        letra (None | str | Unset):
        piso (None | str | Unset):
        telefono (None | str | Unset):
    """

    apellidos: str
    calle: str
    codigo_postal: str
    email: str
    municipio: str
    nif: str
    nombre: str
    numero: str
    provincia_id: UUID
    sexo: DatosInteresadoSexo
    letra: None | str | Unset = UNSET
    piso: None | str | Unset = UNSET
    telefono: None | str | Unset = UNSET
    additional_properties: dict[str, Any] = _attrs_field(init=False, factory=dict)

    def to_dict(self) -> dict[str, Any]:
        apellidos = self.apellidos

        calle = self.calle

        codigo_postal = self.codigo_postal

        email = self.email

        municipio = self.municipio

        nif = self.nif

        nombre = self.nombre

        numero = self.numero

        provincia_id = str(self.provincia_id)

        sexo = self.sexo.value

        letra: None | str | Unset
        if isinstance(self.letra, Unset):
            letra = UNSET
        else:
            letra = self.letra

        piso: None | str | Unset
        if isinstance(self.piso, Unset):
            piso = UNSET
        else:
            piso = self.piso

        telefono: None | str | Unset
        if isinstance(self.telefono, Unset):
            telefono = UNSET
        else:
            telefono = self.telefono

        field_dict: dict[str, Any] = {}
        field_dict.update(self.additional_properties)
        field_dict.update(
            {
                "apellidos": apellidos,
                "calle": calle,
                "codigoPostal": codigo_postal,
                "email": email,
                "municipio": municipio,
                "nif": nif,
                "nombre": nombre,
                "numero": numero,
                "provinciaId": provincia_id,
                "sexo": sexo,
            }
        )
        if letra is not UNSET:
            field_dict["letra"] = letra
        if piso is not UNSET:
            field_dict["piso"] = piso
        if telefono is not UNSET:
            field_dict["telefono"] = telefono

        return field_dict

    @classmethod
    def from_dict(cls, src_dict: Mapping[str, Any]) -> Self:
        d = dict(src_dict)
        apellidos = d.pop("apellidos")

        calle = d.pop("calle")

        codigo_postal = d.pop("codigoPostal")

        email = d.pop("email")

        municipio = d.pop("municipio")

        nif = d.pop("nif")

        nombre = d.pop("nombre")

        numero = d.pop("numero")

        provincia_id = UUID(d.pop("provinciaId"))

        sexo = DatosInteresadoSexo(d.pop("sexo"))

        def _parse_letra(data: object) -> None | str | Unset:
            if data is None:
                return data
            if isinstance(data, Unset):
                return data
            return cast(None | str | Unset, data)

        letra = _parse_letra(d.pop("letra", UNSET))

        def _parse_piso(data: object) -> None | str | Unset:
            if data is None:
                return data
            if isinstance(data, Unset):
                return data
            return cast(None | str | Unset, data)

        piso = _parse_piso(d.pop("piso", UNSET))

        def _parse_telefono(data: object) -> None | str | Unset:
            if data is None:
                return data
            if isinstance(data, Unset):
                return data
            return cast(None | str | Unset, data)

        telefono = _parse_telefono(d.pop("telefono", UNSET))

        datos_interesado = cls(
            apellidos=apellidos,
            calle=calle,
            codigo_postal=codigo_postal,
            email=email,
            municipio=municipio,
            nif=nif,
            nombre=nombre,
            numero=numero,
            provincia_id=provincia_id,
            sexo=sexo,
            letra=letra,
            piso=piso,
            telefono=telefono,
        )

        datos_interesado.additional_properties = d
        return datos_interesado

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
