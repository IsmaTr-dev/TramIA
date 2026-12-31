# Bloque 1: prueba de `defer`

STATUS: APPROVED (2026-12-31) · Depende de: 0 · Contexto común: [plan.md](../plan.md)

## Objetivo

Comprobar con el Agent SDK real que una escritura puede quedar en espera de aprobación, sobrevivir a un reinicio y ejecutarse una sola vez. El código es desechable; lo que se conserva es la conclusión.

## Decisiones

- **Modelo:** `claude-haiku-5-5`, configurable por variable de entorno. El resultado vale para ese modelo; si el bloque 9 usa otro, se repite.
- **Credencial:** la suscripción Pro, con un token de `claude setup-token` en `CLAUDE_CODE_OAUTH_TOKEN` (`.env`). `ANTHROPIC_API_KEY` sin definir, porque tendría prioridad. Solo para esta prueba local: `ia-service` usará API key, y antes del bloque 9 se repite una comprobación corta con ella.
- **Presupuesto:** 1 USD en total según la estimación del SDK (con la suscripción no es un cobro); `max_budget_usd=0.05` y `max_turns=6` por llamada.
- **Plan B, solo si `defer` falla:** "proponer y ejecutar". La tool registra una acción pendiente, el código la ejecuta al aprobar y Claude se entera en un turno nuevo.
- **Ejecución única:** primero se mide qué hace `defer` sin protección. El criterio se cumple con una protección propia: reserva atómica de la aprobación por `tool_use_id` antes de permitir.
- **`defer` falla si** la llamada no se recupera tras reiniciar, cambian los argumentos, se escribe sin aprobación o no se consigue la ejecución única con la protección.

## Alcance

1. Proyecto aparte en `ia-service/spikes/defer/`, con sus propias dependencias (`claude-agent-sdk==0.2.205`, que trae la CLI 2.1.358). Una tool de lectura y otra de escritura simuladas; la escritura añade una línea a un fichero.
2. Primero los tests sin coste: decisión del hook como función pura y acumulador de presupuesto.
3. Hook `PreToolUse`: permite la lectura, difiere la escritura y deniega lo demás.
4. Cada fase (pedir y decidir) corre en un proceso distinto. Agente con `tools=[]`, `setting_sources=[]`, `strict_mcp_config=True` y `cwd` fijo.
5. La misma prueba en un contenedor (`python:3.14-slim`, usuario sin privilegios, sesiones y estado en volúmenes con nombre): se pide en un contenedor y se aprueba en otro nuevo.
6. ADR con resultado y ajustes para el bloque 9, incluida la caducidad de las sesiones.
7. Antes de la pull request se borra `spikes/` en un commit; queda en el historial.

## Escenarios

- Aprobar, y rechazar.
- Dos escrituras en una respuesta, aprobadas una a una. Si el modelo no las pide juntas, el intento no cuenta.
- Sin Bash ni ficheros.
- Reanudar dos veces, seguidas y a la vez, sin y con protección.
- Matar el proceso justo después de escribir y reanudar.
- Mandar un prompt nuevo con la acción pendiente.

## Lo que ya sabemos (documentación consultada el 2026-12-31)

- `defer` termina el turno con `stop_reason: "tool_deferred"`, y `deferred_tool_use` trae `id`, `name` e `input`.
- Se reanuda con `query()`, el `session_id`, los mismos hooks y **sin prompt**. Requiere `claude-agent-sdk` 0.2.191 o superior.
- Al reanudar, el hook vuelve a dispararse y debe devolver `allow` o `deny`. No se restaura el modo de permisos: se pasan las mismas opciones.
- Con varias escrituras en una respuesta solo queda pendiente la primera; Claude debe repetir las demás. Requiere la CLI 2.1.349 o superior.
- Si la API reintenta la respuesta sin streaming, puede no quedar ninguna pendiente.
- Un prompt enviado al reanudar, si el hook vuelve a diferir, se responde sin el resultado de la tool.
- Si la tool no está disponible al reanudar, el motivo es `tool_deferred_unavailable`; la llamada sigue pendiente y los prompts no llegan a Claude.
- Las sesiones se guardan en disco y se borran a los 30 días por defecto.
- Si un hook falla, por defecto la llamada **sigue** al flujo normal de permisos: se usa `on_failure="block"` y `permission_mode="dontAsk"`.
- La búsqueda de tools está activa por defecto y aplaza las tools propias: se desactiva con `ENABLE_TOOL_SEARCH=false`.
- `max_budget_usd` cuenta solo cada llamada y puede pasarse en una respuesta; `total_cost_usd` al reanudar acumula toda la sesión y es una estimación.
- La documentación no garantiza la ejecución única al reanudar.

Referencias: [hooks](https://code.claude.com/docs/en/hooks), [hooks del SDK](https://code.claude.com/docs/en/agent-sdk/hooks), [aprobaciones](https://code.claude.com/docs/en/agent-sdk/user-input), [sesiones](https://code.claude.com/docs/en/agent-sdk/sessions), [coste](https://code.claude.com/docs/en/agent-sdk/cost-tracking), [tool search](https://code.claude.com/docs/en/agent-sdk/tool-search).

## Fuera de este bloque

FastAPI, base de datos, interfaz, `mcp-server` y tools reales.

## Criterios de aceptación

- Aprobar tras reiniciar el contenedor ejecuta la escritura exactamente una vez, con los argumentos mostrados.
- Rechazar no la ejecuta, y Claude continúa sabiendo que se ha rechazado.
- Dos escrituras en un mismo turno acaban aprobándose una a una.
- Con `tools=[]`, el agente no tiene Bash ni acceso a ficheros.
- El ADR recoge resultado, versión del SDK, coste y decisión.
