# Bloque 7: `mcp-server`

STATUS: DRAFT · Depende de: 3 · Contexto común: [plan.md](../plan.md)

## Objetivo

Exponer las consultas del tramitador por MCP, de forma que las use el asistente y también cualquier cliente externo, como Claude Code.

## Alcance

1. Tools de lectura: `buscar_expedientes`, `obtener_expediente`, `consultar_requisitos_pendientes` y `leer_documento`.
2. Resource con la definición del procedimiento.
3. Transporte Streamable HTTP y claves de acceso propias: `CLAVE_MCP_IA` para el asistente y `CLAVE_MCP_EXTERNO` para clientes como Claude Code.
4. Llamadas a la API con `CLAVE_EXPEDIENTES_MCP`, de solo lectura, y el cliente generado en el bloque 3.
5. Instrucciones para conectarlo a Claude Code, con la clave en la cabecera `Authorization`.

## A tener en cuenta

- **Ninguna tool de escritura**, ni siquiera deshabilitada: un cliente externo se saltaría la aprobación del bloque 9.
- La descripción de cada tool dice cuándo usarla, el formato de cada parámetro y un ejemplo.
- Respuestas breves y útiles para el modelo: resultados acotados, sin campos internos y con el total cuando se recorta.
- Errores accionables: "el número de expediente tiene el formato X" en lugar de "no encontrado".
- `leer_documento` devuelve contenido no fiable; debe ir delimitado e identificado como tal.
- La API del SDK `mcp` cambia entre las ramas 1.x y 2.x: usar la documentación de la 2.x.

- La clave con la que se llama a `mcp-server` no se reenvía: a la API va la suya.
- El cliente está en `mcp_server.expedientes_api` (`AuthenticatedClient`). Compose todavía no pasa `CLAVE_EXPEDIENTES_MCP` a este servicio.
- `AuthSettings` del SDK está pensado para OAuth y exige un `issuer_url`. Comprobar si basta con un middleware propio que compare la clave.

Referencia: [autorización en el SDK de Python](https://py.sdk.modelcontextprotocol.io/v2/run/authorization/).

## Fuera de este bloque

Servidor OAuth completo, escrituras y Agent SDK.

## Por decidir

- Qué devuelve `leer_documento`: texto extraído, páginas concretas o también imágenes para documentos escaneados.
- Límite de resultados y de tamaño de documento.
- Si añadir un prompt MCP, por ejemplo "resumir expediente".

## Criterios de aceptación

- MCP Inspector lista y ejecuta todas las tools y el resource.
- Desde Claude Code se busca un expediente y se consulta qué le falta.
- Sin clave, o con una desconocida, se rechaza la petición.
- La API rechaza cualquier escritura con la clave de `mcp-server`.
- Un test comprueba la lista exacta de tools, para que nadie añada una escritura sin darse cuenta.
