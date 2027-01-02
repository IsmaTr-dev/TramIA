from http import HTTPStatus
from typing import Any
from urllib.parse import quote
from uuid import UUID

import httpx2

from ...client import AuthenticatedClient, Client
from ...models.problema import Problema
from ...types import Response


def _get_kwargs(
    id: UUID,
    documento_id: UUID,
) -> dict[str, Any]:

    _kwargs: dict[str, Any] = {
        "method": "get",
        "url": "/expedientes/{id}/documentos/{documento_id}/contenido".format(
            id=quote(str(id), safe=""),
            documento_id=quote(str(documento_id), safe=""),
        ),
    }

    return _kwargs


def _parse_response(
    *, client: AuthenticatedClient | Client, response: httpx2.Response
) -> Problema:
    response_default = Problema.from_dict(response.json())

    return response_default


def _build_response(
    *, client: AuthenticatedClient | Client, response: httpx2.Response
) -> Response[Problema]:
    return Response(
        status_code=HTTPStatus(response.status_code),
        content=response.content,
        headers=response.headers,
        parsed=_parse_response(client=client, response=response),
    )


def sync_detailed(
    id: UUID,
    documento_id: UUID,
    *,
    client: AuthenticatedClient | Client,
) -> Response[Problema]:
    """
    Args:
        id (UUID):
        documento_id (UUID):

    Raises:
        errors.UnexpectedStatus: If the server returns an undocumented status code and Client.raise_on_unexpected_status is True.
        httpx2.TimeoutException: If the request takes longer than Client.timeout.

    Returns:
        Response[Problema]
    """

    kwargs = _get_kwargs(
        id=id,
        documento_id=documento_id,
    )

    response = client.get_httpx_client().request(
        **kwargs,
    )

    return _build_response(client=client, response=response)


def sync(
    id: UUID,
    documento_id: UUID,
    *,
    client: AuthenticatedClient | Client,
) -> Problema | None:
    """
    Args:
        id (UUID):
        documento_id (UUID):

    Raises:
        errors.UnexpectedStatus: If the server returns an undocumented status code and Client.raise_on_unexpected_status is True.
        httpx2.TimeoutException: If the request takes longer than Client.timeout.

    Returns:
        Problema
    """

    return sync_detailed(
        id=id,
        documento_id=documento_id,
        client=client,
    ).parsed


async def asyncio_detailed(
    id: UUID,
    documento_id: UUID,
    *,
    client: AuthenticatedClient | Client,
) -> Response[Problema]:
    """
    Args:
        id (UUID):
        documento_id (UUID):

    Raises:
        errors.UnexpectedStatus: If the server returns an undocumented status code and Client.raise_on_unexpected_status is True.
        httpx2.TimeoutException: If the request takes longer than Client.timeout.

    Returns:
        Response[Problema]
    """

    kwargs = _get_kwargs(
        id=id,
        documento_id=documento_id,
    )

    response = await client.get_async_httpx_client().request(**kwargs)

    return _build_response(client=client, response=response)


async def asyncio(
    id: UUID,
    documento_id: UUID,
    *,
    client: AuthenticatedClient | Client,
) -> Problema | None:
    """
    Args:
        id (UUID):
        documento_id (UUID):

    Raises:
        errors.UnexpectedStatus: If the server returns an undocumented status code and Client.raise_on_unexpected_status is True.
        httpx2.TimeoutException: If the request takes longer than Client.timeout.

    Returns:
        Problema
    """

    return (
        await asyncio_detailed(
            id=id,
            documento_id=documento_id,
            client=client,
        )
    ).parsed
