from http import HTTPStatus
from typing import Any

import httpx2

from ...client import AuthenticatedClient, Client
from ...models.crear_expediente_body import CrearExpedienteBody
from ...models.problema import Problema
from ...models.resultado_operacion import ResultadoOperacion
from ...types import UNSET, Response, Unset


def _get_kwargs(
    *,
    body: CrearExpedienteBody | Unset = UNSET,
    idempotency_key: str,
) -> dict[str, Any]:
    headers: dict[str, Any] = {}
    headers["Idempotency-Key"] = idempotency_key

    _kwargs: dict[str, Any] = {
        "method": "post",
        "url": "/expedientes",
    }

    if not isinstance(body, Unset):
        _kwargs["files"] = body.to_multipart()

    _kwargs["headers"] = headers
    return _kwargs


def _parse_response(
    *, client: AuthenticatedClient | Client, response: httpx2.Response
) -> Problema | ResultadoOperacion:
    if response.status_code == 201:
        response_201 = ResultadoOperacion.from_dict(response.json())

        return response_201

    response_default = Problema.from_dict(response.json())

    return response_default


def _build_response(
    *, client: AuthenticatedClient | Client, response: httpx2.Response
) -> Response[Problema | ResultadoOperacion]:
    return Response(
        status_code=HTTPStatus(response.status_code),
        content=response.content,
        headers=response.headers,
        parsed=_parse_response(client=client, response=response),
    )


def sync_detailed(
    *,
    client: AuthenticatedClient | Client,
    body: CrearExpedienteBody | Unset = UNSET,
    idempotency_key: str,
) -> Response[Problema | ResultadoOperacion]:
    """
    Args:
        idempotency_key (str):
        body (CrearExpedienteBody | Unset):

    Raises:
        errors.UnexpectedStatus: If the server returns an undocumented status code and Client.raise_on_unexpected_status is True.
        httpx2.TimeoutException: If the request takes longer than Client.timeout.

    Returns:
        Response[Problema | ResultadoOperacion]
    """

    kwargs = _get_kwargs(
        body=body,
        idempotency_key=idempotency_key,
    )

    response = client.get_httpx_client().request(
        **kwargs,
    )

    return _build_response(client=client, response=response)


def sync(
    *,
    client: AuthenticatedClient | Client,
    body: CrearExpedienteBody | Unset = UNSET,
    idempotency_key: str,
) -> Problema | ResultadoOperacion | None:
    """
    Args:
        idempotency_key (str):
        body (CrearExpedienteBody | Unset):

    Raises:
        errors.UnexpectedStatus: If the server returns an undocumented status code and Client.raise_on_unexpected_status is True.
        httpx2.TimeoutException: If the request takes longer than Client.timeout.

    Returns:
        Problema | ResultadoOperacion
    """

    return sync_detailed(
        client=client,
        body=body,
        idempotency_key=idempotency_key,
    ).parsed


async def asyncio_detailed(
    *,
    client: AuthenticatedClient | Client,
    body: CrearExpedienteBody | Unset = UNSET,
    idempotency_key: str,
) -> Response[Problema | ResultadoOperacion]:
    """
    Args:
        idempotency_key (str):
        body (CrearExpedienteBody | Unset):

    Raises:
        errors.UnexpectedStatus: If the server returns an undocumented status code and Client.raise_on_unexpected_status is True.
        httpx2.TimeoutException: If the request takes longer than Client.timeout.

    Returns:
        Response[Problema | ResultadoOperacion]
    """

    kwargs = _get_kwargs(
        body=body,
        idempotency_key=idempotency_key,
    )

    response = await client.get_async_httpx_client().request(**kwargs)

    return _build_response(client=client, response=response)


async def asyncio(
    *,
    client: AuthenticatedClient | Client,
    body: CrearExpedienteBody | Unset = UNSET,
    idempotency_key: str,
) -> Problema | ResultadoOperacion | None:
    """
    Args:
        idempotency_key (str):
        body (CrearExpedienteBody | Unset):

    Raises:
        errors.UnexpectedStatus: If the server returns an undocumented status code and Client.raise_on_unexpected_status is True.
        httpx2.TimeoutException: If the request takes longer than Client.timeout.

    Returns:
        Problema | ResultadoOperacion
    """

    return (
        await asyncio_detailed(
            client=client,
            body=body,
            idempotency_key=idempotency_key,
        )
    ).parsed
