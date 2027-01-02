# Bloque 6: alta desde PDF y primeras evals

STATUS: DRAFT · Depende de: 4 · Contexto común: [plan.md](../plan.md)

## Objetivo

Subir una solicitud en PDF y obtener un alta propuesta que una persona revisa y confirma. Es un **workflow**: los pasos los decide el código, no el modelo.

## Alcance

1. Flujo en `ia-service`: recibir PDF → extraer con salida estructurada → validar por código → devolver propuesta.
2. Tabla `extraccion` y registro de consumo en `uso_llm`.
3. Pantalla de revisión: formulario relleno, con página y fragmento de origen por campo, y avisos en lo dudoso.
4. Confirmación mediante el mismo `POST /expedientes` que el alta manual, con el PDF adjunto.
5. Golden set inicial y script de evaluación en `evals/`.

## Lo que ya sabemos

- Las citas nativas de la API son incompatibles con las salidas estructuradas (error 400): la evidencia va en el propio esquema.
- Los campos ausentes se modelan con `"type": ["string", "null"]`; `nullable` provoca un 400 en Opus 5.6 y Sonnet 5.6.
- Hay que comprobar `stop_reason` antes de usar el resultado: `end_turn`, `max_tokens`, `refusal` o `schema_enforcement_failed`.
- Límites de PDF: 32 MB por petición y 600 páginas. Los nuestros serán mucho menores.
- Opus 5.6 implica retención de datos de 30 días: solo documentos sintéticos.

## A tener en cuenta

- No pedir al modelo un porcentaje de confianza: los avisos salen de la validación (NIF, fechas, importes, campos vacíos, fragmento que no aparece en el documento).
- El texto del PDF son datos, nunca instrucciones. Incluir un caso malicioso en las evals.
- Si la extracción falla, se puede seguir con el alta manual sin volver a subir el fichero.
- Son los primeros endpoints de `ia-service`: exigen `CLAVE_IA_FRONTEND`, que añade el proxy. Como subir un PDF gasta créditos, exigen además una cabecera propia, para que otra web no pueda provocar la subida a través del proxy.

## Fuera de este bloque

Asistente, MCP, procesamiento por lotes y otros tipos de documento.

## Por decidir

- Campos a extraer, a partir del formulario definido en el bloque 2.
- Qué hacer si el documento no es una solicitud de subvención.
- Cómo generar los PDF sintéticos, incluidos los que imitan un escaneo.
- Métricas y mínimo aceptable por campo.
- Presupuesto para las evals, y qué modelos comparar (Opus 5.6, Sonnet 5.6, Haiku 5.5).

## Criterios de aceptación

- Un PDF correcto acaba en un expediente tras la revisión humana, con el documento adjunto.
- Un campo ausente queda vacío y señalado, nunca inventado.
- El PDF malicioso no altera el flujo ni los datos.
- Tests sin coste con cliente simulado para cada `stop_reason`.
- La evaluación informa de acierto por campo, invenciones, coste y latencia.
