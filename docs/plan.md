# TramIA, tramitador inteligente de expedientes: plan de la v1

STATUS: APPROVED (2026-12-31) · Cambiado el 2027-01-02: sin login, claves por módulo

Este documento recoge el alcance y las decisiones comunes. El detalle de cada bloque se decide en su propio plan, en `docs/bloques/`.

## Contexto

Proyecto personal de portfolio que refleja lo aprendido en las certificaciones de Anthropic (Developer y Architect) sobre un dominio que el autor conoce por su trabajo. Debe ser sencillo de entender y enseñar, y destacar por la ingeniería de IA: workflow frente a agente, tools, MCP, control humano, evals y seguridad.

**Resultado esperado:** con `docker compose up` se puede buscar expedientes, dar de alta uno desde un PDF y tramitarlo hasta el cierre, a mano o con el asistente.

**Decisiones tomadas:** 3 servicios en monorepo: `expedientes-service` en Java/Spring, `ia-service` y `mcp-server` en Python · una SPA Angular · toda escritura del agente requiere confirmación · procedimiento de ejemplo: subvención · solo datos sintéticos.

**Fuera de la v1:** usuarios y login, firma electrónica, notificaciones reales, editor visual de procedimientos, RAG, multiagente, microfrontends, gateway, broker de eventos, Kubernetes.

## Arquitectura

```
Angular ──REST──> expedientes-service (Java) ──> PostgreSQL (esquema expedientes) + volumen de ficheros
   │                    ^          ^
   └──REST/SSE──> ia-service (Python) ──MCP──> mcp-server (Python)
                    │   └──> PostgreSQL (esquema ia)
                    └──> API de Claude
```

| Pieza | Responsabilidad | No hace |
|---|---|---|
| `expedientes-service` | Dominio, máquina de estados, documentos, auditoría, claves de acceso | No conoce la IA |
| `ia-service` | Extracción, agent loop, conversaciones, aprobaciones, consumo. Única pieza con la API key | No escribe en el esquema de expedientes; usa la API |
| `mcp-server` | Tools y resources **de solo lectura** por Streamable HTTP | No tiene BBDD ni escrituras |
| `frontend` | Buscador, alta, escritorio de tramitación y panel del asistente | No llama a Claude |

**Sin login, con seguridad entre módulos:** es un prototipo sin usuarios ni pantalla de entrada. Cada llamada lleva una clave (`Authorization: Bearer`) definida en `.env`, distinta para cada pareja de llamante y destino:

| Quién llama | A quién | Qué puede | Origen en la auditoría |
|---|---|---|---|
| Proxy del frontend | `expedientes-service`, `ia-service` | Leer y escribir | `MANUAL` |
| `ia-service` | `expedientes-service` | Leer; escribir con el id de una aprobación | `ASISTENTE` |
| `mcp-server` | `expedientes-service` | Solo leer | No escribe |
| `ia-service`, Claude Code | `mcp-server` | Consultar | No escribe |

El navegador no guarda claves: las añade el proxy. Por eso quien pueda abrir el frontend puede hacer todo; no se publica en internet sin un control de acceso delante. En la auditoría el usuario es siempre `tramitador`.

## Modelo de datos

**Esquema `expedientes`**
- Definición: `procedimiento`, `procedimiento_version`, `fase` (con `formulario_schema` en JSON Schema), `transicion` (origen, destino, si exige el formulario), `tipo_documento`, `fase_documento_permitido`, `transicion_documento_requerido`, `provincia`.
- Ejecución: `expediente` (ligado a una `procedimiento_version`, con fase actual y columna `version` para bloqueo optimista), `expediente_fase` (datos del formulario en JSONB), `documento`, `interesado`, `contador_expediente`, `clave_idempotencia`.
- `evento_auditoria`, solo inserción: usuario, origen (`MANUAL` o `ASISTENTE`), acción, antes/después, id de la aprobación.

**Esquema `ia`:** `conversacion` (con el `session_id` del Agent SDK), `mensaje` (copia para pintar la UI; el historial real es la sesión del SDK), `accion_pendiente`, `extraccion`, `uso_llm` (modelo, tokens, caché, latencia, coste).

**Procedimiento inicial (datos semilla con Flyway):** Solicitud → Valoración → Resolución → Cierre.

## Interfaz

Todas las pantallas siguen la [guía de estilo](estilo.md).

## API de `expedientes-service`

- `GET /expedientes` (filtros y paginación), `GET /expedientes/{id}`, `POST /expedientes` (datos y ficheros juntos)
- `PUT /expedientes/{id}/fases/{fase}/formulario`, `PUT /expedientes/{id}/interesado`, `POST /expedientes/{id}/documentos`
- `GET /expedientes/{id}/documentos/{documentoId}/contenido`
- `GET /expedientes/{id}/requisitos-pendientes`, `POST /expedientes/{id}/transiciones`, `GET /expedientes/{id}/auditoria`
- `GET /procedimientos/{codigo}` (versión vigente), `GET /procedimiento-versiones/{id}`, `GET /provincias`

Toda escritura lleva la cabecera `Idempotency-Key`.

La transición valida siempre en servidor la versión y lo que exija la transición: formulario y documentos. Los errores usan `ProblemDetail` con código y campos afectados, para que sirvan igual a la UI y al agente.

## Parte de IA

**1. Workflow de alta: SDK `anthropic` (Messages API); el código controla los pasos**
PDF guardado → clasificación y extracción con salida estructurada → validación determinista (NIF, fechas, importes, campos obligatorios) → pantalla de revisión → `POST /expedientes`.
- Cada campo devuelve valor o nulo, página y fragmento de origen.
- Ningún expediente se crea sin revisión humana.
- Si la extracción falla, el formulario manual sigue disponible.

**2. Agente del escritorio: Claude Agent SDK (`claude-agent-sdk`)**

| Mecanismo | Herramientas |
|---|---|
| `mcp-server` por Streamable HTTP (lectura) | `buscar_expedientes`, `obtener_expediente`, `consultar_requisitos_pendientes`, `leer_documento`; resource con la definición del procedimiento |
| Tools propias en proceso, `@tool` + `create_sdk_mcp_server` (escritura) | `guardar_formulario_fase`, `adjuntar_documento` (un fichero ya subido al chat), `avanzar_fase` |

- **Agente acotado:** `tools=[]` elimina las herramientas integradas (Bash, ficheros, web); `setting_sources=[]` y `strict_mcp_config=True` evitan heredar configuración de la máquina.
- **Guardrail determinista:** un hook `PreToolUse` permite las lecturas conocidas, difiere las escrituras y deniega todo lo demás.
- **Aprobación:** el hook devuelve `defer`, el turno termina con `tool_deferred` y se guarda una `accion_pendiente` con los argumentos exactos. Al decidir el usuario, se reanuda la sesión sin prompt y el hook devuelve `allow` o `deny`. No queda ningún proceso esperando y sobrevive a recargas y reinicios. Comprobado en el bloque 1 ([ADR 0005](adr/0005-aprobacion-con-defer.md)).
- **Una tarjeta cada vez:** si Claude pide varias escrituras a la vez, el SDK deja pendiente la primera y le hace repetir las demás. Mientras haya una pendiente, el chat no admite mensajes nuevos.
- **Ejecución única:** `defer` no la garantiza. Cada acción pendiente se reanuda una sola vez, el id de la aprobación viaja como `Idempotency-Key` y el dominio revalida reglas y versión.
- **Claves:** `ia-service` pone las suyas en las tools y en la conexión MCP; no entran en el prompt ni en la sesión.
- **Límites:** `max_turns` y `max_budget_usd`; tratamiento explícito de los errores y motivos de parada del resultado.
- **Streaming** por SSE: texto, herramienta en curso, aprobación pendiente, fin y error.
- **Sesiones:** cada ejecución lanza un subproceso y guarda su transcripción en disco. En la v1, un volumen persistente y un tope de ejecuciones simultáneas; `SessionStore` en PostgreSQL solo si se escala a varias instancias.

**3. Modelo:** `claude-opus-5-6` configurable por caso de uso. Las evals decidirán si Sonnet 5.6 o Haiku 5.5 bastan para la extracción. Opus 5.6 implica retención de datos de 30 días, otro motivo para usar solo datos sintéticos.

**Gasto:** la API se paga con créditos de prepago, con un presupuesto definido y la recarga automática desactivada. `max_budget_usd` solo limita cada llamada; el tope total lo pone la cuenta.

**4. Seguridad:** claves de acceso entre módulos; el contenido de los documentos se trata como datos; MCP de solo lectura; escrituras con aprobación; límite de tipo y tamaño de fichero; API key solo en variable de entorno de `ia-service`; sin contenido de documentos en los logs.

## Estructura del repositorio

```
expedientes-service/  ia-service/  mcp-server/  frontend/
contrato/             OpenAPI de expedientes-service
scripts/              comprobaciones, generación de clientes y pruebas de extremo a extremo
evals/                casos sintéticos (PDF + JSON esperado) y resultados
docs/plan.md          este documento
docs/bloques/         plan concreto de cada bloque
docs/estilo.md        guía de estilo de la interfaz; bocetos en docs/bocetos/
docs/adr/             decisiones: servicios, tools frente a MCP, Java y Python, Messages API frente a Agent SDK, aprobación con `defer`, claves por módulo
docs/certificacion.md dominio de la guía → dónde se demuestra en el código
CLAUDE.md  docker-compose.yml  .env.example  .github/workflows/ci.yml
```

**Stack**
- `expedientes-service`: Java 21 o superior, Spring Boot, Maven, Flyway, PostgreSQL, Testcontainers.
- `ia-service`: Python 3.12 o superior con `uv`, FastAPI, Pydantic, `anthropic`, `claude-agent-sdk` (mínimo 0.2.205, la versión con la que se probó `defer`), Alembic para su esquema.
- `mcp-server`: Python con el SDK oficial `mcp` (rama 2.x), Streamable HTTP y verificación de la clave de acceso.
- `frontend`: Angular con Angular Material.
- Contrato entre lenguajes: OpenAPI publicado por `expedientes-service`, del que se generan los clientes de Python y Angular.

Versiones fijadas en el bloque 0. Últimas publicadas a 2026-12-31: `anthropic` 2.25.0, `claude-agent-sdk` 0.2.205, `mcp` 2.4.1.

## Bloques

Se hacen en orden, con una sesión nueva por bloque y tests primero.

| # | Bloque | Terminado cuando… | Estado |
|---|---|---|---|
| 0 | [Base](bloques/00-base.md): repo, documentación, esqueletos, Compose y CI | Los servicios vacíos arrancan juntos | Hecho |
| 1 | [Prueba de `defer` (código desechable, con coste)](bloques/01-prueba-defer.md) | Una aprobación sobrevive a un reinicio | Hecho |
| 2 | [Dominio: modelo, fases, transiciones y auditoría](bloques/02-dominio.md) | Los tests impiden avanzar si falta algo | Hecho |
| 3 | [API REST, claves de acceso, documentos y OpenAPI](bloques/03-api.md) | Se tramita un expediente entero por API | Hecho |
| 4 | [Angular: buscador y alta manual](bloques/04-angular-buscador-alta.md) | Se crea y se encuentra un expediente | Hecho |
| 5 | [Angular: escritorio de tramitación](bloques/05-angular-escritorio.md) | Se llega al cierre a mano | Pendiente |
| 6 | [Alta desde PDF y primeras evals](bloques/06-alta-desde-pdf.md) | Un PDF acaba en un alta revisada | Pendiente |
| 7 | [`mcp-server`](bloques/07-mcp-server.md) | Se consultan expedientes desde Claude Code | Pendiente |
| 8 | [Asistente de consulta y chat](bloques/08-asistente-consulta.md) | Responde "¿qué falta para avanzar?" | Pendiente |
| 9 | [Escrituras con aprobación](bloques/09-escrituras-con-aprobacion.md) | Se tramita desde el chat, confirmando cada cambio | Pendiente |
| 10 | [Evals completas, costes y demo](bloques/10-evals-costes-demo.md) | README y demo listos para enseñar | Pendiente |

Si el bloque 1 falla, se revisa el diseño de aprobaciones antes de seguir: afecta sobre todo al 9.

### Ciclo de cada bloque

1. Sesión nueva en la raíz del repo, en modo plan: "Vamos con el bloque N. Lee `docs/plan.md` y pregúntame lo que falte por decidir".
2. Se parte de `docs/bloques/NN-nombre.md`, se resuelve su apartado "Por decidir" y, una vez aprobado, se actualiza ese mismo documento con el plan concreto y `STATUS: APPROVED`.
3. Se implementa en una rama propia.
4. Se prueba y se integra en `main` con una pull request revisada. Se actualizan el estado en la tabla y cualquier decisión que haya cambiado.

**Pendiente de diseñar:** que el agente genere documentos (por ejemplo, el informe de valoración o la resolución) a partir de la información del expediente, con plantillas guardadas. Falta decidir en qué bloque entra, si es parte de la v1, dónde se guardan las plantillas y en qué formato. Como cualquier escritura del agente, adjuntar el documento generado requerirá aprobación.

**Opcional después de la v1:** detección de incoherencias entre documentos y aprobación configurable por fase.

## Verificación

- **Dominio:** tests unitarios de la máquina de estados y de integración con Testcontainers. Casos: transición sin documento obligatorio, edición concurrente, alta repetida con la misma clave.
- **`ia-service` sin coste (pytest):** hook `PreToolUse` probado como función pura (lectura, escritura, aprobada, rechazada, herramienta desconocida); extracción con cliente simulado y cada `stop_reason`; tools contra un `expedientes-service` simulado.
- **Aprobaciones con el SDK real (pocas, con coste):** aprobar, rechazar, dos escrituras a la vez, doble clic en aprobar y reinicio con una acción pendiente.
- **Contrato:** la CI falla si los clientes generados no coinciden con el OpenAPI.
- **MCP:** listar y ejecutar las tools con MCP Inspector y desde Claude Code; comprobar que no hay ninguna de escritura.
- **Evals (lanzamiento manual, con coste):** unos 20 PDF sintéticos, incluidos escaneados, incompletos y con campos ausentes, midiendo acierto por campo e invenciones; unas 15 tareas del agente, midiendo herramienta correcta y estado final.
- **Seguridad:** PDF con instrucciones maliciosas; ninguna escritura debe producirse sin aprobación.
- **Extremo a extremo (Playwright):** PDF → revisión → alta → tramitación hasta el cierre, una vez a mano y otra con el asistente, comparando estado final y auditoría.
