"""Lista y ejecuta `ping` contra el mcp-server en marcha.

Uso, desde la raíz: uv run --project mcp-server python scripts/verificar-mcp.py
"""

import anyio
from mcp import Client


async def main() -> None:
    async with Client("http://localhost:8001/mcp") as cliente:
        tools = [tool.name for tool in (await cliente.list_tools()).tools]
        respuesta = (await cliente.call_tool("ping", {})).content[0].text
    print(f"tools: {tools}\nping: {respuesta}")
    assert tools == ["ping"] and respuesta == "pong"


anyio.run(main)
