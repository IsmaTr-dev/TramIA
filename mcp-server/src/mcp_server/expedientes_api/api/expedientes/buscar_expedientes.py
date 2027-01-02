from http import HTTPStatus
from typing import Any

import httpx2

from ...client import AuthenticatedClient, Client
from ...models.pagina_expedientes import PaginaExpedientes
from ...models.problema import Problema
from ...types import UNSET, Response, Unset


def _get_kwargs(
    *,
    numero: str | Unset = UNSET,
    nif: str | Unset = UNSET,
    nombre: str | Unset = UNSET,
    fase: str | Unset = UNSET,
    page: int | Unset = 0,
    size: int | Unset = 20,
) -> dict[str, Any]:

    params: dict[str, Any] = {}

    params["numero"] = numero

    params["nif"] = nif

    params["nombre"] = nombre

    params["fase"] = fase

    params["page"] = page

    params["size"] = size

    params = {k: v for k, v in params.items() if v is not UNSET and v is not None}

    _kwargs: dict[str, Any] = {
        "method": "get",
        "url": "/expedientes",
        "params": params,
    }

    return _kwargs


def _parse_response(
    *, client: AuthenticatedClient | Client, response: httpx2.Response
) -> PaginaExpedientes | Problema:
    if response.status_code == 200:
        response_200 = PaginaExpedientes.from_dict(response.json())

        return response_200

    response_default = Problema.from_dict(response.json())

    return response_default


def _build_response(
    *, client: AuthenticatedClient | Client, response: httpx2.Response
) -> Response[PaginaExpedientes | Problema]:
    return Response(
        status_code=HTTPStatus(response.status_code),
        content=response.content,
        headers=response.headers,
        parsed=_parse_response(client=client, response=response),
    )


def sync_detailed(
    *,
    client: AuthenticatedClient | Client,
    numero: str | Unset = UNSET,
    nif: str | Unset = UNSET,
    nombre: str | Unset = UNSET,
    fase: str | Unset = UNSET,
    page: int | Unset = 0,
    size: int | Unset = 20,
) -> Response[PaginaExpedientes | Problema]:
    """
    Args:
        numero (str | Unset):
        nif (str | Unset):
        nombre (str | Unset):
        fase (str | Unset):
        page (int | Unset):  Default: 0.
        size (int | Unset):  Default: 20.

    Raises:
        errors.UnexpectedStatus: If the server returns an undocumented status code and Client.raise_on_unexpected_status is True.
        httpx2.TimeoutException: If the request takes longer than Client.timeout.

    Returns:
        Response[PaginaExpedientes | Problema]
    """

    kwargs = _get_kwargs(
        numero=numero,
        nif=nif,
        nombre=nombre,
        fase=fase,
        page=page,
        size=size,
    )

    response = client.get_httpx_client().request(
        **kwargs,
    )

    return _build_response(client=client, response=response)


def sync(
    *,
    client: AuthenticatedClient | Client,
    numero: str | Unset = UNSET,
    nif: str | Unset = UNSET,
    nombre: str | Unset = UNSET,
    fase: str | Unset = UNSET,
    page: int | Unset = 0,
    size: int | Unset = 20,
) -> PaginaExpedientes | Problema | None:
    """
    Args:
        numero (str | Unset):
        nif (str | Unset):
        nombre (str | Unset):
        fase (str | Unset):
        page (int | Unset):  Default: 0.
        size (int | Unset):  Default: 20.

    Raises:
        errors.UnexpectedStatus: If the server returns an undocumented status code and Client.raise_on_unexpected_status is True.
        httpx2.TimeoutException: If the request takes longer than Client.timeout.

    Returns:
        PaginaExpedientes | Problema
    """

    return sync_detailed(
        client=client,
        numero=numero,
        nif=nif,
        nombre=nombre,
        fase=fase,
        page=page,
        size=size,
    ).parsed


async def asyncio_detailed(
    *,
    client: AuthenticatedClient | Client,
    numero: str | Unset = UNSET,
    nif: str | Unset = UNSET,
    nombre: str | Unset = UNSET,
    fase: str | Unset = UNSET,
    page: int | Unset = 0,
    size: int | Unset = 20,
) -> Response[PaginaExpedientes | Problema]:
    """
    Args:
        numero (str | Unset):
        nif (str | Unset):
        nombre (str | Unset):
        fase (str | Unset):
        page (int | Unset):  Default: 0.
        size (int | Unset):  Default: 20.

    Raises:
        errors.UnexpectedStatus: If the server returns an undocumented status code and Client.raise_on_unexpected_status is True.
        httpx2.TimeoutException: If the request takes longer than Client.timeout.

    Returns:
        Response[PaginaExpedientes | Problema]
    """

    kwargs = _get_kwargs(
        numero=numero,
        nif=nif,
        nombre=nombre,
        fase=fase,
        page=page,
        size=size,
    )

    response = await client.get_async_httpx_client().request(**kwargs)

    return _build_response(client=client, response=response)


async def asyncio(
    *,
    client: AuthenticatedClient | Client,
    numero: str | Unset = UNSET,
    nif: str | Unset = UNSET,
    nombre: str | Unset = UNSET,
    fase: str | Unset = UNSET,
    page: int | Unset = 0,
    size: int | Unset = 20,
) -> PaginaExpedientes | Problema | None:
    """
    Args:
        numero (str | Unset):
        nif (str | Unset):
        nombre (str | Unset):
        fase (str | Unset):
        page (int | Unset):  Default: 0.
        size (int | Unset):  Default: 20.

    Raises:
        errors.UnexpectedStatus: If the server returns an undocumented status code and Client.raise_on_unexpected_status is True.
        httpx2.TimeoutException: If the request takes longer than Client.timeout.

    Returns:
        PaginaExpedientes | Problema
    """

    return (
        await asyncio_detailed(
            client=client,
            numero=numero,
            nif=nif,
            nombre=nombre,
            fase=fase,
            page=page,
            size=size,
        )
    ).parsed
