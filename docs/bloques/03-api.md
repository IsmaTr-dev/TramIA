# Bloque 3: API REST, claves de acceso, documentos y OpenAPI

STATUS: APPROVED (2027-01-02) · Depende de: 2 · Contexto común: [plan.md](../plan.md)

## Objetivo

Exponer el dominio con una API que usen por igual Angular, `ia-service` y `mcp-server`. Es el contrato de todo lo que viene después. No hay login: se protegen las llamadas entre módulos.

## Decisiones

| Decisión | Elección |
|---|---|
| Usuarios | No hay. En `creado_por`, auditoría e idempotencia figura siempre `tramitador` |
| Acceso | Una clave por cada llamante, en `Authorization: Bearer` |
| Origen `ASISTENTE` | Lo decide la clave con la que se llama, no un dato de la petición |
| Ficheros | Solo PDF, 10 MB como máximo |
| Versión del expediente | Campo `version` en cada escritura sobre un expediente existente |
| Búsqueda | Número, NIF, nombre o apellidos y fase; los más recientes primero |
| Clientes generados | `openapi-generator` (`typescript-angular`) y `openapi-python-client`, con una copia en cada servicio Python |

## Claves de acceso

| Variable | La presenta | Permite | Auditoría |
|---|---|---|---|
| `CLAVE_EXPEDIENTES_FRONTEND` | Proxy del frontend | Leer y escribir | `MANUAL` |
| `CLAVE_EXPEDIENTES_IA` | `ia-service` | Leer; escribir con el id de una aprobación | `ASISTENTE` |
| `CLAVE_EXPEDIENTES_MCP` | `mcp-server` | Solo leer | No escribe |

- Con `CLAVE_EXPEDIENTES_IA`, la `Idempotency-Key` de una escritura debe ser el id de la aprobación (un UUID), que se anota en `aprobacion_id`. Así cada aprobación escribe una sola vez.
- Sin clave o con una desconocida, 401. Con la de `mcp-server` intentando escribir, 403.
- El servicio no arranca si falta una clave o si dos coinciden. Se comparan en tiempo constante.
- Sin clave solo se accede a `/actuator/health`, al contrato y a Swagger UI.
- El navegador no guarda ninguna clave: la añade el proxy (nginx en Compose, el de Angular con `npm start`), que sustituye cualquier `Authorization` que llegue.
- El proxy solo atiende a `localhost` y `127.0.0.1`, y no hay CORS. Con la `Idempotency-Key` obligatoria, otra web abierta en el mismo navegador no puede escribir a través de él.
- Las claves de `ia-service` y de `mcp-server` llegan en los bloques 6 y 7.

**Límite asumido:** quien pueda abrir el frontend puede hacer todo. Los puertos solo se publican en `127.0.0.1`; no se debe exponer en internet sin un control de acceso delante.

## API

| Método y ruta | Notas |
|---|---|
| `GET /expedientes` | `numero`, `nif`, `nombre`, `fase`, `page`, `size` |
| `GET /expedientes/{id}` | Interesado, fases con sus datos, documentos, `version` y versión del procedimiento |
| `POST /expedientes` | `multipart/form-data`: parte `alta` (JSON) y parte `ficheros`. Responde 201 |
| `PUT /expedientes/{id}/fases/{fase}/formulario` | `{version, datos}` |
| `PUT /expedientes/{id}/interesado` | `{version, interesado}` |
| `POST /expedientes/{id}/documentos` | `multipart/form-data`: `version`, `tipo` y el fichero |
| `GET /expedientes/{id}/documentos/{documentoId}/contenido` | Los bytes del PDF, para descargarlo o para que lo lea la IA |
| `GET /expedientes/{id}/requisitos-pendientes` | |
| `POST /expedientes/{id}/transiciones` | `{version, faseDestino}` |
| `GET /expedientes/{id}/auditoria` | Por orden cronológico |
| `GET /procedimientos/{codigo}` | Versión vigente: fases, formularios, transiciones y tipos de documento. Para el alta |
| `GET /procedimiento-versiones/{id}` | Lo mismo de la versión que usa un expediente |
| `GET /provincias` | Catálogo |

- Toda escritura exige la cabecera `Idempotency-Key`. El dominio ya la aplica (bloque 2); aquí solo se recibe.
- Búsqueda: los filtros se combinan. `nif` es exacto; `numero` admite un trozo cualquiera, sin distinguir mayúsculas; `nombre` busca palabra a palabra en nombre y apellidos: tienen que estar todas, en cualquier orden y posición, sin distinguir mayúsculas, tildes ni `ñ` de `n` (con `translate` de PostgreSQL, sin extensiones; [bloque 4](04-angular-buscador-alta.md)). Páginas de 20, 100 como máximo.
- La búsqueda responde `{contenido, page, size, total}`, con `page` desde 0. Cada resultado lleva `id`, `numero`, `nif`, `nombre`, `apellidos`, `fase` y `creadoEn`.
- En el alta, la parte `alta` lleva `procedimiento`, `interesado`, `datos` y `documentos`, una lista de `{tipo}` en el mismo orden que los `ficheros`: el primer tipo es el del primer fichero. Si no coinciden en número, es un 400.
- Ninguna respuesta incluye la ruta de almacenamiento.

## Documentos

- Una interfaz de almacenamiento con una implementación en disco, sobre el volumen `documentos`.
- **La ruta sale del SHA-256 del contenido, nunca del nombre original.** La huella de idempotencia incluye la ruta: con una ruta distinta en cada intento, reintentar una subida daría `CLAVE_REUTILIZADA`.
- El fichero se guarda antes de la transacción. Si esta falla queda huérfano, y se acepta: el mismo contenido reutiliza el mismo fichero.
- Se comprueba la cabecera `%PDF-` y el tamaño, no la extensión ni el tipo que declare el cliente.
- La descarga va como adjunto, con `X-Content-Type-Options: nosniff`.
- Límites: 10 MB por fichero y 25 MB por petición en Spring (por defecto, 1 MB por fichero); `client_max_body_size 30m` en nginx (por defecto, 1 MB), para que el rechazo lo dé el servicio. Tomcat debe aceptar leer lo que sobra (`max-swallow-size`), o el cliente recibe un corte en vez del error.

## Errores

Toda respuesta de error es `ProblemDetail` con `codigo`, `campos` y `documentos`, también las que genera Spring antes de llegar al dominio.

| Estado | Códigos |
|---|---|
| 400 | `PETICION_NO_VALIDA` (nuevo): JSON mal formado, falta una cabecera o una parte obligatoria |
| 401 | `NO_AUTENTICADO` (nuevo) |
| 403 | `SIN_PERMISO` (nuevo) |
| 404 | `NO_ENCONTRADO` |
| 409 | `CONFLICTO_VERSION`, `TRANSICION_NO_PERMITIDA`, `FASE_NO_EDITABLE` |
| 413 | `FICHERO_DEMASIADO_GRANDE` (nuevo) |
| 415 | `FICHERO_NO_PERMITIDO` (nuevo) |
| 422 | `REQUISITOS_PENDIENTES`, `FORMULARIO_NO_VALIDO`, `DATOS_NO_VALIDOS`, `DOCUMENTO_NO_PERMITIDO`, `CLAVE_REUTILIZADA` |
| 500 | `ERROR_INTERNO` (nuevo), sin detalles internos |

- Los campos llevan su sección: `interesado.nif`, `datos.titulo`. Cambia lo que devuelve el dominio y sus tests.
- El texto dice qué falta o qué falla y cómo corregirlo: lo leerá también el agente.
- Un alta sin `interesado`, sin `procedimiento` o con un documento nulo es un 400, no un 500.

## Contrato y clientes

- El OpenAPI se versiona en `contrato/expedientes.json`. Un test lo compara con el que publica el servicio y falla si difieren.
- Para que la comparación sea estable: claves ordenadas y un `servers` fijo (si no, incluye el puerto aleatorio del test).
- `scripts/generar-clientes.sh` genera `frontend/src/app/api/`, `ia-service/src/ia_service/expedientes_api/` y `mcp-server/src/mcp_server/expedientes_api/`. El código generado se guarda en el repo, no se edita y queda fuera del lint.
- Hay una copia en cada servicio Python porque cada imagen Docker solo ve su carpeta.
- La CI ejecuta el script y falla si el resultado cambia algo.
- Versiones de los generadores fijadas. `openapi-python-client` 0.30.0 genera con `httpx2`, como el resto del repo. `openapi-generator` necesita Java.
- springdoc publica OpenAPI 3.1. Si un generador falla con él, se publica 3.0.
- Las respuestas se declaran `application/json`: con `*/*`, `openapi-python-client` las omite (comprobado al probar los generadores).

## A tener en cuenta

- El alta lleva sus documentos (como mínimo, la solicitud firmada): datos y ficheros llegan en la misma operación.
- `.env` local necesita las claves nuevas, o Compose no arranca.

## Fuera de este bloque

Interfaz, extracción de datos, usuarios y login, y las claves que reciben `ia-service` y `mcp-server`.

## Orden de implementación

Cada paso empieza por su test.

1. Prueba corta de generación: el alta `multipart` en los dos generadores. Si alguno no sirve, se ajusta la forma de la petición antes de seguir.
2. Claves, permisos y origen.
3. Errores `ProblemDetail` y campos con sección.
4. Almacenamiento y validación de ficheros.
5. Escrituras.
6. Lecturas: catálogos, detalle, descarga, auditoría y buscador.
7. Contrato versionado, clientes y CI.
8. Proxy del frontend (nginx y `npm start`), Compose y `.env.example`.
9. ADR 0006: sin login, claves por módulo.

## Criterios de aceptación

- Un test recorre un expediente del alta al cierre solo por HTTP, con resolución concedida y denegada.
- Sin clave se responde 401; escribir con la clave de solo lectura, 403.
- Con la clave del frontend, la auditoría dice `MANUAL`. Con la de `ia-service`, `ASISTENTE` con el id de aprobación, y sin ese id no se escribe.
- Repetir una escritura con la misma clave de idempotencia, subidas incluidas, devuelve el mismo resultado sin duplicar nada; reutilizarla con otro contenido da error.
- Un fichero que no es PDF o pasa de 10 MB se rechaza con su `ProblemDetail`, también a través del proxy de Compose.
- La CI falla si el OpenAPI y los clientes generados no coinciden.

## Resultado (2027-01-02)

Los criterios se cumplen en local: `./mvnw verify`, los tests de Python y los de Angular pasan. Con Compose desde cero, el cliente Python generado lleva un expediente del alta al cierre y los dos proxies ponen la clave. La CI no se ha ejecutado todavía sobre esta rama.

Concretado al implementarlo:

- En el alta se guardan primero los ficheros y después se comprueba el resto: una petición rechazada deja ficheros huérfanos.
- Con la clave de `ia-service`, el id de la aprobación debe ir en minúsculas, la forma canónica del UUID: otra grafía sería otra clave de idempotencia y se escribiría dos veces.
- El proxy de `/ia/` todavía no pone clave (bloque 6).
- En el contrato, los campos que pueden venir vacíos se declaran nulos; sin eso, el cliente Python falla al leerlos.
- `openapi-python-client` descartaba la respuesta `application/pdf` y leía una descarga correcta como un error. Se le indica que la trate como binario (`scripts/openapi-python-client.yml`).
- El cliente de Angular compila, pero no se ha usado todavía contra el servicio (bloque 4).
