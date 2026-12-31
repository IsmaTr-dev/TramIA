# Bloque 1: prueba de `defer`

STATUS: DRAFT · Depende de: 0 · Contexto común: [plan.md](../plan.md)

## Objetivo

Comprobar con el Agent SDK real que una escritura puede quedar en espera de aprobación, sobrevivir a un reinicio y ejecutarse una sola vez. El código es desechable; lo que se conserva es la conclusión.

## Alcance

1. Script mínimo en `ia-service/spikes/defer/` con una tool de lectura y otra de escritura simuladas (la escritura anota en un fichero).
2. Hook `PreToolUse`: permite la lectura, difiere la escritura y deniega lo demás.
3. Reanudación en un proceso nuevo tras aprobar o rechazar.
4. La misma prueba dentro de un contenedor, con las sesiones en un volumen.
5. ADR con el resultado y los ajustes necesarios para el bloque 9.

## Lo que ya sabemos (documentación consultada el 2026-12-31)

- `defer` termina el turno con `stop_reason: "tool_deferred"`, y `deferred_tool_use` trae `id`, `name` e `input`.
- Se reanuda con `query()`, el `session_id`, los mismos hooks y **sin prompt**. Requiere `claude-agent-sdk` 0.2.191 o superior.
- Al reanudar, el hook vuelve a dispararse y debe devolver `allow` o `deny`.
- Con varias escrituras en una respuesta solo queda pendiente la primera; Claude debe repetir las demás.
- Un prompt enviado con una llamada pendiente hace que se responda sin el resultado de la tool.
- Si la tool no está disponible al reanudar, el motivo es `tool_deferred_unavailable`.
- Las sesiones se guardan en disco y se borran a los 30 días por defecto.

Referencias: [hooks](https://code.claude.com/docs/en/hooks), [aprobaciones](https://code.claude.com/docs/en/agent-sdk/user-input), [sesiones](https://code.claude.com/docs/en/agent-sdk/sessions).

## Fuera de este bloque

FastAPI, base de datos, interfaz, `mcp-server` y tools reales.

## Requisitos previos

Credenciales de la API de Claude. Las pruebas tienen coste: fijar `max_turns` y `max_budget_usd` desde el principio.

## Por decidir

- Presupuesto máximo para la prueba.
- Modelo: `claude-opus-5-6`, el previsto para el asistente, o uno más barato para la prueba.
- Plan B si falla: `can_use_tool` con el proceso en espera, o bucle manual con la Messages API.

## Criterios de aceptación

- Aprobar tras reiniciar el contenedor ejecuta la escritura exactamente una vez, con los argumentos mostrados.
- Rechazar no la ejecuta, y Claude continúa sabiendo que se ha rechazado.
- Dos escrituras en un mismo turno acaban aprobándose una a una.
- Con `tools=[]`, el agente no tiene Bash ni acceso a ficheros.
- El ADR recoge resultado, versión del SDK, coste y decisión.
