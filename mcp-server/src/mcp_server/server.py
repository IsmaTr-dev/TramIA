"""Servidor MCP de TramIA. Es de solo lectura: aquí nunca se registran tools de escritura."""

from mcp.server import MCPServer
from mcp.server.transport_security import TransportSecuritySettings
from starlette.applications import Starlette
from starlette.requests import Request
from starlette.responses import JSONResponse

# Nombres con los que se puede llamar al servidor: desde el equipo y desde otro contenedor
HOSTS = ["localhost", "127.0.0.1", "mcp-server"]

mcp = MCPServer("tramia")


@mcp.tool()
def ping() -> str:
    """Comprueba que el servidor MCP responde."""
    return "pong"


@mcp.custom_route("/health", methods=["GET"])
async def health(_: Request) -> JSONResponse:
    return JSONResponse({"status": "UP"})


def crear_app() -> Starlette:
    # En un contenedor se escucha en 0.0.0.0: la protección contra DNS rebinding se declara a mano
    seguridad = TransportSecuritySettings(
        allowed_hosts=[f"{host}:*" for host in HOSTS],
        allowed_origins=[f"http://{host}:*" for host in HOSTS],
    )
    return mcp.streamable_http_app(transport_security=seguridad)
