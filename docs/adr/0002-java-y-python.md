# ADR 0002: Java para el dominio y Python para la IA

Estado: aceptada (2026-12-31)

## Contexto

El dominio necesita transacciones, validación y concurrencia. La parte de IA depende de los SDK de Anthropic y MCP.

## Decisión

`expedientes-service` en Java 25 con Spring Boot. `ia-service` y `mcp-server` en Python 3.14. El contrato entre ambos mundos es el OpenAPI que publica el servicio Java.

## Alternativas

- **Todo en Python:** un solo lenguaje, pero no refleja el dominio de trabajo que el autor conoce.
- **Todo en Java:** el Agent SDK de Claude no se ofrece para Java.

## Consecuencias

- Dos cadenas de herramientas en local y en la CI.
- Los clientes se generan desde el OpenAPI (bloque 3) y la CI comprobará que coinciden.
