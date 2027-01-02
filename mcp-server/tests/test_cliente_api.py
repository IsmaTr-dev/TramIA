"""El cliente generado entiende las respuestas de expedientes-service, también con nulos."""

from uuid import UUID

import httpx2

from mcp_server.expedientes_api import AuthenticatedClient
from mcp_server.expedientes_api.api.expedientes import descargar_documento
from mcp_server.expedientes_api.models import FaseRecorrida, ResultadoOperacion


def test_se_crea_con_la_clave_de_acceso():
    cliente = AuthenticatedClient(base_url="http://expedientes-service:8080", token="clave")

    assert cliente.token == "clave"


def test_lee_un_resultado_sin_documento():
    resultado = ResultadoOperacion.from_dict(
        {
            "expedienteId": "01900000-0000-7000-8000-000000000000",
            "numero": "SUB-2027-000001",
            "fase": "SOLICITUD",
            "version": 0,
            "documentoId": None,
        }
    )

    assert resultado.documento_id is None


def test_lee_una_fase_sin_cerrar():
    fase = FaseRecorrida.from_dict(
        {
            "codigo": "SOLICITUD",
            "datos": {"titulo": "Huerto urbano"},
            "entradaEn": "2027-01-02T10:00:00Z",
            "cerradaEn": None,
            "cerradaPor": None,
        }
    )

    assert fase.cerrada_en is None
    assert fase.datos["titulo"] == "Huerto urbano"


def test_descarga_un_documento_como_bytes():
    def responder(_: httpx2.Request) -> httpx2.Response:
        return httpx2.Response(
            200, content=b"%PDF-1.7 contenido", headers={"Content-Type": "application/pdf"}
        )

    cliente = AuthenticatedClient(
        base_url="http://expedientes-service:8080",
        token="clave",
        httpx_args={"transport": httpx2.MockTransport(responder)},
    )
    cualquiera = UUID("01900000-0000-7000-8000-000000000000")

    fichero = descargar_documento.sync(cualquiera, cualquiera, client=cliente)

    assert fichero.payload.read() == b"%PDF-1.7 contenido"
