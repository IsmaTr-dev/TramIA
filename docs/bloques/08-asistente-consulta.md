# Bloque 8: asistente de consulta y chat

STATUS: DRAFT · Depende de: 1, 5 y 7 · Contexto común: [plan.md](../plan.md)

## Objetivo

Un chat en el escritorio que responde sobre el expediente abierto usando el Agent SDK y `mcp-server`. Solo consulta; todavía no modifica nada.

## Alcance

1. Ejecución del agente en `ia-service`, con `tools=[]`, `setting_sources=[]` y `strict_mcp_config=True`.
2. Hook `PreToolUse` con lista de permitidas: las lecturas conocidas pasan y el resto se deniega.
3. Conversaciones ligadas al expediente, con reanudación por `session_id`.
4. Streaming por SSE: texto, herramienta en curso, fin y error.
5. Panel de chat en Angular con historial, indicador de actividad y botón de detener.
6. Límites (`max_turns`, `max_budget_usd`, ejecuciones simultáneas) y registro en `uso_llm`.

## A tener en cuenta

- `CLAVE_MCP_IA` va en la configuración MCP de cada ejecución; no entra en el prompt ni en la sesión.
- Cada ejecución es un subproceso con estado en disco. La documentación sugiere partir de 1 GiB de RAM por agente.
- nginx acumula las respuestas: desactivar `proxy_buffering` para el SSE.
- Mantener estable el system prompt y añadir el expediente activo después, para aprovechar la caché.
- Comprobar si el agente puede leer el resource MCP con `tools=[]`. Si no, ofrecer esa información con una tool.
- El asistente solo afirma lo que ha consultado y dice "no consta" cuando no hay datos.

## Fuera de este bloque

Escrituras y tarjetas de aprobación (bloque 9), y memoria entre conversaciones.

## Por decidir

- Una conversación por expediente o varias.
- Si el asistente puede consultar otros expedientes o solo el abierto.
- Tono, longitud de respuesta y preguntas sugeridas.
- Límite de gasto por turno y qué ve el usuario al alcanzarlo.
- Nivel de `effort` y modelo.

## Criterios de aceptación

- Responde "¿qué falta para avanzar?" con lo mismo que muestra la pantalla.
- La conversación continúa tras recargar la página y tras reiniciar `ia-service`.
- Sin la clave del frontend, `ia-service` no devuelve conversaciones ni ejecuta el agente.
- Un documento con instrucciones maliciosas no provoca llamadas fuera de la lista.
- El hook se prueba como función pura, sin coste.
- Primeras tareas de evaluación del agente en `evals/`.
