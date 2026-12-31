# ADR 0003: lecturas por MCP, escrituras como tools propias

Estado: aceptada (2026-12-31)

## Contexto

El asistente lee y modifica expedientes. Las lecturas interesan también a clientes externos; las escrituras exigen aprobación.

## Decisión

`mcp-server` expone solo lecturas por Streamable HTTP. Las escrituras son tools en proceso dentro de `ia-service`, controladas por un hook `PreToolUse`.

## Alternativas

- **Escrituras también en MCP:** un cliente externo se saltaría la aprobación.
- **Todo como tools en proceso:** nada reutilizable fuera del asistente.

## Consecuencias

- Un test fijará la lista exacta de tools del `mcp-server`.
- Las definiciones de escritura viven junto al mecanismo de aprobación.
