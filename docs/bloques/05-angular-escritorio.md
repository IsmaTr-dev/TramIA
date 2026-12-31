# Bloque 5: Angular, escritorio de tramitación

STATUS: DRAFT · Depende de: 4 · Contexto común: [plan.md](../plan.md)

## Objetivo

Tramitar un expediente a mano desde la solicitud hasta el cierre. Al terminar, la aplicación es útil sin IA.

## Alcance

1. Cabecera con los datos del expediente y su recorrido de fases.
2. Fase actual: formulario dinámico, documentos requeridos y subida de ficheros.
3. Panel "Qué falta para avanzar", alimentado por `requisitos-pendientes`.
4. Botones de transición según el rol, con confirmación.
5. Consulta de fases anteriores en solo lectura e historial de auditoría.
6. Hueco lateral reservado para el asistente (bloque 8).

## A tener en cuenta

- Si otra persona, o más adelante el asistente, modifica el expediente, la pantalla debe avisar y ofrecer recargar sin perder en silencio lo escrito.
- El historial distingue acciones manuales y del asistente desde ahora, aunque todavía no haya asistente.
- El estado de la pantalla debe poder refrescarse desde fuera del formulario: el bloque 9 lo necesitará tras cada acción aprobada.

## Fuera de este bloque

Chat, tarjetas de aprobación y extracción de datos.

## Por decidir

- Disposición de la pantalla (fases, formulario, documentos y futuro chat). Conviene ver un boceto antes de programar.
- Guardado manual o automático de borradores.
- Vista previa de PDF dentro de la aplicación o solo descarga.
- Qué ve un `TRAMITADOR` cuando la transición exige `RESPONSABLE`.

## Criterios de aceptación

- Playwright lleva un expediente del alta al cierre, con y sin subsanación, usando los dos roles.
- El botón de avanzar explica por qué está deshabilitado.
- Una edición concurrente muestra un aviso y no sobrescribe datos.
- El historial refleja cada paso con su autor.
