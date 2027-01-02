# Bloque 9: escrituras con aprobación

STATUS: DRAFT · Depende de: 1 y 8 · Contexto común: [plan.md](../plan.md)

## Objetivo

El asistente tramita el expediente proponiendo cambios que el usuario aprueba uno a uno. Es la pieza central de la demo.

**Antes de planificar, leer el ADR del bloque 1.** Si `defer` no funcionó como se esperaba, este diseño cambia.

## Alcance

1. Tools en proceso (`@tool` y `create_sdk_mcp_server`): `guardar_formulario_fase`, `adjuntar_documento` y `avanzar_fase`.
2. El hook difiere las escrituras y crea una `accion_pendiente` con los argumentos exactos.
3. Endpoints para aprobar y rechazar, y reanudación de la sesión.
4. Tarjeta de aprobación en el chat: qué va a cambiar, valor anterior y nuevo, y motivo opcional al rechazar.
5. Subida de ficheros en el chat, para que `adjuntar_documento` trabaje sobre algo ya subido.
6. Refresco del escritorio tras cada acción ejecutada.
7. Auditoría con origen `ASISTENTE` e id de la aprobación.

## Reglas

- Se ejecuta exactamente lo que mostraba la tarjeta. Si el expediente ha cambiado desde entonces, falla y se propone de nuevo.
- El id de la aprobación viaja como `Idempotency-Key`: aprobar dos veces ejecuta una. La API lo anota como id de aprobación y sin él no deja escribir a `ia-service`.
- Aprobar y rechazar solo entra por el frontend. El agente no tiene ninguna tool para decidir.
- Con una acción pendiente, el chat no admite mensajes nuevos.
- Solo queda pendiente una escritura cada vez; Claude repite las demás.
- La regla la aplican el hook y el dominio, no el prompt.

## Fuera de este bloque

Aprobación configurable por fase, aprobaciones de otra persona y generación de documentos.

## Por decidir

- Si el usuario puede editar los valores en la tarjeta o solo aprobar y rechazar.
- Si las acciones pendientes caducan.
- Qué ocurre si el usuario edita el formulario a mano con una acción pendiente.
- Cómo se avisa al volver a un expediente con algo por aprobar.

## Criterios de aceptación

- Se tramita un expediente hasta el cierre desde el chat, confirmando cada cambio.
- Funcionan: rechazo, doble clic en aprobar, dos escrituras en un turno, recarga de página y reinicio con una acción pendiente.
- Una aprobación sobre un expediente modificado no sobrescribe nada.
- Un documento malicioso puede, como mucho, provocar una tarjeta; nunca una escritura.
- El estado final y la auditoría equivalen a los de la tramitación manual, salvo el origen.
