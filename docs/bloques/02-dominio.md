# Bloque 2: dominio

STATUS: APPROVED (2026-12-31) · Depende de: 0 · Contexto común: [plan.md](../plan.md)

## Objetivo

Modelar procedimientos, expedientes y fases en `expedientes-service`, con las reglas de tramitación aplicadas en el servidor. Es la garantía de que ni una persona ni la IA pueden saltarse un requisito.

## Decisiones

| Decisión | Elección |
|---|---|
| Recorrido | Solicitud → Valoración → Resolución → Cierre. Sin subsanación ni desistimiento: dependen del ciudadano, que no usa la aplicación |
| Retroceso | No se retrocede. Solo se edita la fase actual |
| Requisitos | Van en la transición: puede exigir el formulario, documentos, ambos o nada |
| Documentos | Cada fase indica cuáles se pueden subir; cada transición, cuáles de ellos exige |
| Versiones | Cada expediente conserva la versión del procedimiento con la que se creó, con sus formularios y requisitos |
| Roles | Uno solo, `TRAMITADOR`, con toda la responsabilidad. Las transiciones no exigen rol |
| Identificadores | `uuid` (UUIDv7) |
| Número de expediente | `SUB-2026-000123`: contador por procedimiento y año (hora de Madrid), sin huecos |
| Municipio | Texto libre. La provincia sale de un catálogo de 52, con su código del INE |
| Persistencia | Spring Data JPA |
| JSON Schema | `json-schema-validator` de networknt 3.x, con la comprobación de `format` activada. Solo para los formularios de las fases |
| Auditoría | Un usuario de base de datos para las migraciones y otro para la aplicación. Cada evento guarda solo lo que cambia |
| Idempotencia | En el dominio, desde este bloque |

## Procedimiento de subvención

| Fase | Formulario | Documentos que se pueden subir |
|---|---|---|
| Solicitud | `titulo`, `descripcion`, `presupuestoTotal`, `importeSolicitado`, `fechaInicioPrevista` | Solicitud firmada, memoria del proyecto |
| Valoración | `puntuacion` (entero de 0 a 100), `informe`, `propuesta` (favorable o desfavorable) | Informe de valoración |
| Resolución | `sentido` (concedida o denegada), `importeConcedido`, `fecha`, `motivacion` | Resolución |
| Cierre | Ninguno | Ninguno |

| Transición | Exige formulario | Documentos exigidos |
|---|---|---|
| Solicitud → Valoración | sí | Solicitud firmada |
| Valoración → Resolución | sí | Informe de valoración |
| Resolución → Cierre | sí | Resolución |

- La memoria del proyecto es opcional: sirve de ejemplo de documento permitido y no exigido.
- Los campos de cada formulario son obligatorios. `importeConcedido` solo se admite, y se exige, si el sentido es "concedida".
- Los importes son mayores que cero.
- Cada fase tiene una sola salida.

## Interesado

Un interesado por expediente, solo persona física, sin representantes. Sus datos se guardan con el expediente: no hay censo de personas.

| Campo | Obligatorio | Validación |
|---|---|---|
| NIF o NIE | sí | Formato y letra de control |
| Nombre, apellidos | sí | No vacíos |
| Sexo | sí | Hombre o mujer |
| Provincia | sí | Del catálogo |
| Municipio | sí | Texto libre |
| Código postal | sí | 5 cifras; las dos primeras son el código de la provincia |
| Calle | sí | No vacía |
| Número | sí | Texto, admite "s/n" |
| Piso, letra | no | Texto |
| Email | sí | Formato |
| Teléfono | no | 9 cifras |

## Modelo de datos

Todas las columnas son obligatorias salvo las marcadas como opcionales.

### Definición

Se rellenan con los datos semilla y la aplicación solo las lee.

```text
procedimiento
  id                        uuid          clave
  codigo                    text          único, "SUB"
  nombre                    text

procedimiento_version
  id                        uuid          clave
  procedimiento_id          uuid          → procedimiento
  numero                    integer       único por procedimiento
  publicada_en              timestamptz

fase
  id                        uuid          clave
  procedimiento_version_id  uuid          → procedimiento_version
  codigo                    text          único por versión, "SOLICITUD"
  nombre                    text
  orden                     integer       1 a 4
  formulario_schema         jsonb         opcional

transicion
  id                        uuid          clave
  fase_origen_id            uuid          → fase
  fase_destino_id           uuid          → fase
  exige_formulario          boolean       el de la fase de origen

tipo_documento
  id                        uuid          clave
  codigo                    text          único, "SOLICITUD_FIRMADA"
  nombre                    text

fase_documento_permitido
  fase_id                   uuid          → fase
  tipo_documento_id         uuid          → tipo_documento

transicion_documento_requerido
  transicion_id             uuid          → transicion
  fase_id                   uuid          → la fase de origen de la transición
  tipo_documento_id         uuid          → tipo_documento

provincia
  id                        uuid          clave
  codigo                    char(2)       único, código del INE
  nombre                    text
```

- La fase inicial es la de `orden` 1. La final es la que no tiene transición de salida.
- La base de datos impide exigir un documento que la fase de origen no permite, con claves foráneas compuestas sobre `fase_id`.

### Expediente

```text
expediente
  id                        uuid          clave
  numero                    text          único, "SUB-2026-000123"
  procedimiento_version_id  uuid          → procedimiento_version
  fase_actual_id            uuid          → fase, de esa misma versión
  version                   integer       control de ediciones simultáneas
  creado_por                text
  creado_en                 timestamptz
  actualizado_por           text
  actualizado_en            timestamptz

interesado
  id                        uuid          clave
  expediente_id             uuid          → expediente, único
  nif                       text
  nombre                    text
  apellidos                 text
  sexo                      text          HOMBRE o MUJER
  provincia_id              uuid          → provincia
  municipio                 text
  codigo_postal             char(5)
  calle                     text
  numero                    text
  piso                      text          opcional
  letra                     text          opcional
  email                     text
  telefono                  text          opcional

expediente_fase
  id                        uuid          clave
  expediente_id             uuid          → expediente
  fase_id                   uuid          → fase, única por expediente
  datos                     jsonb         lo escrito en el formulario
  entrada_en                timestamptz
  cerrada_en                timestamptz   opcional
  cerrada_por               text          opcional

documento
  id                        uuid          clave
  expediente_fase_id        uuid          → expediente_fase
  tipo_documento_id         uuid          → tipo_documento
  nombre_original           text
  tipo_mime                 text
  tamano_bytes              bigint
  sha256                    char(64)
  ruta_almacenamiento       text
  subido_por                text
  subido_en                 timestamptz
```

- No hay columna de estado: un expediente está cerrado cuando su fase actual es Cierre.
- La fila de `expediente_fase` se crea al entrar en la fase. La de Cierre nunca se cierra.
- `documento` guarda solo la ficha; el fichero llega en el bloque 3.
- Índices para el buscador: número, NIF, apellidos y fase actual.

### Auditoría y control

```text
evento_auditoria
  id                        uuid          clave
  expediente_id             uuid          → expediente
  usuario                   text
  origen                    text          MANUAL o ASISTENTE
  accion                    text
  antes                     jsonb         opcional, solo lo que cambia
  despues                   jsonb         opcional, solo lo que cambia
  aprobacion_id             uuid          opcional
  creado_en                 timestamptz

contador_expediente
  procedimiento_id          uuid          → procedimiento
  anio                      integer
  ultimo                    integer

clave_idempotencia
  id                        uuid          clave
  usuario                   text
  clave                     text          única por usuario
  operacion                 text
  huella                    char(64)      resumen del contenido recibido
  expediente_id             uuid          → expediente
  respuesta                 jsonb         lo devuelto la primera vez
  creado_en                 timestamptz
```

## Alcance

1. **Usuarios de base de datos:** `expedientes_admin` es el dueño del esquema y lo usa Flyway. La aplicación usa `expedientes`, que en la auditoría solo puede insertar y leer, y en las tablas de definición solo leer. Cambian `db/init/`, Compose, `.env.example`, la configuración, los tests y `scripts/verificar-permisos.sh`. El volumen local hay que recrearlo (`docker compose down -v`), con pérdida de sus datos.
2. **Migraciones Flyway** con las tablas del modelo de datos.
3. **Datos semilla:** el procedimiento, sus fases, transiciones, documentos permitidos y exigidos, un JSON Schema por formulario y las provincias.
4. **Operaciones de dominio:**

| Operación | Qué hace |
|---|---|
| Crear expediente | Recibe interesado, formulario de Solicitud y documentos. Exige lo mismo que la transición que sale de Solicitud. Todo o nada |
| Guardar formulario | Guarda el de la fase actual, aunque esté incompleto |
| Corregir interesado | Solo en Solicitud |
| Registrar documento | Metadatos de un documento permitido en la fase actual |
| Consultar requisitos pendientes | Campos y documentos que faltan para cada transición de salida |
| Avanzar de fase | Aplica la transición si no falta nada |

## Reglas

**Tramitación**

- Un expediente nuevo usa la versión más reciente del procedimiento y la conserva.
- Una versión publicada no se modifica: cambiar el procedimiento es añadir filas de una versión nueva.
- Avanzar exige que la transición exista y que se cumpla lo que pide: formulario válido, si lo exige, y sus documentos.
- Si una transición no exige el formulario, la fase puede cerrarse sin él y ya no se podrá rellenar.
- Cuentan los documentos subidos en la fase de origen.
- "Requisitos pendientes" y "avanzar de fase" usan la misma lógica, para que nunca se contradigan.
- Al guardar se aceptan campos vacíos, pero no tipos ni formatos erróneos. Un campo vacío se omite.
- Lo que JSON Schema no puede expresar va en Java: la letra del NIF o NIE, el código postal según la provincia, `importeSolicitado` ≤ `presupuestoTotal` e `importeConcedido` ≤ `importeSolicitado`.
- Los documentos no se borran. Registrar otro del mismo tipo conserva el anterior.

**Concurrencia e idempotencia**

- Toda escritura sobre un expediente existente recibe la versión que vio quien la pide. Si ya no es la actual, falla con conflicto.
- Toda modificación actualiza `version`, `actualizado_por` y `actualizado_en`, aunque el cambio sea en otra tabla (formulario, interesado o documento).
- Toda escritura, incluida el alta, recibe una clave de idempotencia. Repetirla con el mismo contenido devuelve el resultado original; con otro contenido, da error.
- La clave se comprueba antes que la versión, para que un reintento no acabe en conflicto. Se guarda en la misma transacción que el cambio.

**Auditoría y origen**

- Cada cambio deja un evento en la misma transacción.
- El dominio no sabe nada de la IA: cada operación recibe el usuario, el origen de la acción y, si existe, el id de la aprobación. La autenticación llega en el bloque 3.

**Errores**

- Cada error lleva un código estable y lo que falla: `TRANSICION_NO_PERMITIDA`, `REQUISITOS_PENDIENTES`, `FORMULARIO_NO_VALIDO`, `DATOS_NO_VALIDOS`, `DOCUMENTO_NO_PERMITIDO`, `FASE_NO_EDITABLE`, `CONFLICTO_VERSION`, `CLAVE_REUTILIZADA` y `NO_ENCONTRADO`.

## Orden de implementación

Cada paso empieza por su test.

1. Usuarios de base de datos y permisos.
2. Migraciones de definición y datos semilla. Se sustituye el test que hoy espera solo `flyway_schema_history`.
3. Validación: formularios, NIF y NIE, y reglas en Java.
4. Alta: número, interesado, documentos, auditoría e idempotencia.
5. Guardar, corregir y registrar, con control de versión.
6. Requisitos pendientes y avance de fase.
7. Versión nueva del procedimiento, y actualizar el ADR 0001 con el usuario de migraciones.

## Fuera de este bloque

Controladores REST, login y almacenamiento de ficheros (bloque 3).

## Criterios de aceptación

- Tests de integración con PostgreSQL real (Testcontainers) recorren el procedimiento completo, con resolución concedida y denegada.
- No se crea un expediente si falta un dato obligatorio o la solicitud firmada.
- No se avanza si falta un documento exigido, el formulario exigido no es válido o la transición no existe. Cada caso indica qué falta.
- Una transición que no exige formulario, o que no exige documentos, avanza sin ellos.
- No se puede subir un documento no permitido en la fase, ni configurar una transición que lo exija.
- De dos ediciones desde la misma versión, una gana y la otra recibe un conflicto.
- Repetir una escritura con la misma clave no duplica nada; reutilizarla con otro contenido da error.
- Publicar una versión nueva del procedimiento no altera los expedientes existentes.
- Todo cambio deja un evento de auditoría. Si la operación falla, no queda ni evento ni número consumido.
- El usuario de la aplicación recibe un error de permisos al modificar o borrar la auditoría.
- `./mvnw verify` pasa en local.

## Resultado (2026-12-31)

Los criterios se cumplen: `./mvnw verify` pasa en local. Desde un entorno nuevo, el sistema completo arranca sano con Compose, y `scripts/verificar-permisos.sh` y `scripts/verificar-mcp.py` pasan. La CI no se ha ejecutado todavía sobre esta rama.

Concretado al implementarlo:

- La librería de JSON Schema es la 3.0.9, la última publicada en Maven Central.
- Los importes se leen de JSONB como decimales exactos.
- Una petición repetida a la vez que la primera la espera, con un bloqueo de PostgreSQL sobre la clave.
- Una fase sin formulario, como Cierre, no admite guardado: un expediente cerrado no cambia.
- La aplicación tampoco puede cambiar ni borrar la ficha de un documento.
- Las operaciones se reparten en tres servicios: alta, edición y tramitación. Los paquetes se organizan por funcionalidad y por tipo, con sus límites comprobados con ArchUnit.
