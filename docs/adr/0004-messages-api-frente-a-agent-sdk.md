# ADR 0004: Messages API para el alta, Agent SDK para el asistente

Estado: aceptada (2026-12-31)

## Contexto

Hay dos usos distintos de la IA: extraer datos de un PDF, con pasos conocidos, y asistir en la tramitación, donde los pasos dependen de la conversación.

## Decisión

- **Alta desde PDF:** un workflow con el SDK `anthropic`. El código decide los pasos y valida el resultado.
- **Asistente:** un agente con `claude-agent-sdk`, sin herramientas integradas y con límites de turnos y gasto.

## Alternativas

- **Agent SDK para todo:** más coste y menos previsibilidad en una tarea de pasos fijos.
- **Bucle propio sobre Messages API para el asistente:** habría que programar sesiones, hooks y reanudación. Es el plan B si la prueba del bloque 1 falla.

## Consecuencias

- Dos integraciones que mantener y evaluar por separado.
- El mecanismo de aprobación depende del SDK y se valida en el bloque 1.
