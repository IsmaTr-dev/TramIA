# ADR 0005: aprobación de escrituras con `defer`

Estado: aceptada (2026-12-31)

## Contexto

El asistente no puede escribir sin que el usuario apruebe. La aprobación debe sobrevivir a un reinicio y la escritura ejecutarse una sola vez. El bloque 1 lo comprobó con código desechable.

- **Versiones:** `claude-agent-sdk` 0.2.205 con la CLI 2.1.358.
- **Modelo:** `claude-haiku-5-5`.
- **Credencial:** token de la suscripción Pro, no API key.
- **Coste:** unos 0,015 USD estimados por el SDK en 30 sesiones (con la suscripción no hay cargo).
- **Código:** `ia-service/spikes/defer/` en el commit `d65064b`.

## Decisión

Se usa `defer`, **acompañado de una protección propia**. Sola, la función no garantiza la ejecución única. El plan B ("proponer y ejecutar") no hace falta.

## Resultados

Cada fase corrió en un proceso nuevo en local y en un contenedor nuevo (con el estado en un volumen), con el mismo resultado.

| Escenario | Resultado |
|---|---|
| Aprobar tras reiniciar | Una escritura, con los argumentos mostrados |
| Rechazar | No escribe; Claude recibe el motivo y lo cuenta |
| Dos escrituras en una respuesta | Queda pendiente la primera; Claude repite la segunda, que también se aprueba |
| `tools=[]` | Solo las dos tools propias; sin shell ni ficheros |
| Aprobar dos veces seguidas | Una escritura, incluso sin protección: la segunda reanudación no hace nada |
| Aprobar dos veces **a la vez** | Sin protección, **dos** escrituras; con ella, una |
| Proceso muerto **tras escribir** | Sin protección, al reanudar se **escribe otra vez**; con ella, no |
| Prompt nuevo con una acción pendiente | Claude responde al prompt y la llamada **se pierde**: aprobar después no escribe nada |

La protección probada fue una reserva atómica por `tool_use_id` en el hook. Que se denieguen argumentos distintos de los aprobados solo está probado como función pura.

## Ajustes para los bloques 8 y 9

1. **Ejecución única en dos capas.** Una sola reanudación a la vez por conversación (la acción pasa de pendiente a en curso de forma atómica) y `Idempotency-Key` en el dominio.
2. **La reserva sola no basta tras un corte.** Con la escritura hecha y el resultado perdido, denegar el reintento hizo que Claude dijera que no se había escrito. Se propone dejar que el reintento de la misma aprobación llegue al dominio y que este devuelva el resultado original. No está probado.
3. **Bloquear el chat con una acción pendiente** es obligatorio, en el servidor y no solo en la interfaz.
4. **El system prompt no debe prohibir los reintentos en general.** Con "si una escritura falla, no la repitas", Claude no repitió la segunda escritura aplazada.
5. **Reanudar sin nada pendiente no devuelve ningún mensaje de resultado.** Se trata como ya resuelta, no como error.
6. **Configuración:** `tools=[]`, `setting_sources=[]`, `strict_mcp_config=True`, `permission_mode="dontAsk"`, `on_failure="block"` en el hook, `ENABLE_TOOL_SEARCH=false`, `claude-agent-sdk` 0.2.205 o superior y `CLAUDE_CONFIG_DIR` dentro del volumen.
7. **Caducidad:** las sesiones se borran a los 30 días por defecto. Las acciones pendientes deben caducar antes, o hay que ampliar `cleanupPeriodDays`.
8. **Gasto:** `max_budget_usd` es por llamada y `total_cost_usd` acumula la sesión al reanudar; `uso_llm` no debe sumar ambos.

## Sin comprobar

- Con API key y con el modelo que use el bloque 9: repetir los escenarios antes de empezarlo.
- `tool_deferred_unavailable`, el reintento sin streaming (que según la documentación puede no dejar ninguna llamada pendiente) y la caducidad de sesiones.
- El estado de la transcripción después de dos reanudaciones simultáneas.
