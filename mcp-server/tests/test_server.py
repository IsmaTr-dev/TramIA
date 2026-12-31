import anyio
import pytest
from mcp import Client
from starlette.testclient import TestClient

from mcp_server.server import crear_app, mcp


@pytest.fixture(scope="module")
def http():
    with TestClient(crear_app(), base_url="http://localhost:8001") as cliente:
        yield cliente


def test_lista_y_ejecuta_ping():
    async def escenario():
        async with Client(mcp) as cliente:
            tools = await cliente.list_tools()
            resultado = await cliente.call_tool("ping", {})
        return [tool.name for tool in tools.tools], resultado

    nombres, resultado = anyio.run(escenario)

    assert nombres == ["ping"]
    assert resultado.content[0].text == "pong"


def test_salud(http):
    respuesta = http.get("/health")

    assert respuesta.status_code == 200
    assert respuesta.json() == {"status": "UP"}


def test_rechaza_un_host_desconocido(http):
    respuesta = http.post("/mcp", json={}, headers={"Host": "atacante.example"})

    assert respuesta.status_code == 421
