# Bloque 0: base

STATUS: APPROVED (2026-12-31) · Contexto común: [plan.md](../plan.md)

## Objetivo

Un repositorio que arranca entero con un comando y en el que cada bloque posterior solo añade funcionalidad. Sin lógica de negocio ni llamadas a Claude.

## Decisiones

| Decisión | Elección |
|---|---|
| Java | 25 (LTS) |
| Spring Boot | 4.2.1 |
| Angular | 22, con Angular Material y npm |
| Node | 24, fijado en `.nvmrc` (Angular 22 no admite Node 23) |
| Python | 3.14, fijado en `.python-version` |
| PostgreSQL | 18 |
| Librerías de IA | `anthropic` 2.25.0, `claude-agent-sdk` 0.2.205, `mcp` 2.4.1. Cada una se añade en el bloque que la usa; en este solo `mcp` |
| Paquete base Java | `dev.tramia` |
| Idioma del código | Dominio en español (`Expediente`, `Fase`) y términos técnicos en inglés (`Repository`, `Controller`) |
| Commits y documentación | Español, con Conventional Commits (`feat:`, `fix:`) |
| Lint y formato | Java: Spotless con google-java-format · Python: `ruff` · Angular: angular-eslint y Prettier |
| Remoto | Repo local ahora; GitHub cuando se quiera publicar |

## Alcance

1. **Repositorio:** `git init` con rama `main`, `.gitignore`, `.editorconfig`, `.env.example` y README mínimo. La documentación actual va en el primer commit; el bloque se implementa en la rama `bloque/00-base`.
2. **`CLAUDE.md`:** qué es el proyecto, límites entre servicios, comandos, convenciones (incluido que se trabaja en español) y enlace a `docs/plan.md`.
3. **Esqueletos**, cada uno con comprobación de salud y al menos un test:
   - `expedientes-service`: Spring Boot, Maven Wrapper, Actuator, conexión a PostgreSQL y Flyway sin tablas de negocio.
   - `ia-service`: FastAPI con `uv`, conexión a PostgreSQL y Alembic preparado sobre el esquema `ia`, sin tablas de negocio.
   - `mcp-server`: SDK `mcp` por Streamable HTTP, con una tool `ping` de prueba y una ruta `/health` propia.
   - `frontend`: Angular con una página que muestra el estado de `expedientes-service` y de `ia-service`.
4. **Base de datos:** dos esquemas, `expedientes` e `ia`, cada uno con su usuario propietario. Ningún usuario puede leer ni escribir en el esquema del otro, ni crear objetos en `public`.
5. **Docker Compose:** los cuatro servicios y PostgreSQL, con volúmenes para base de datos, documentos y sesiones del agente.
6. **CI en GitHub Actions:** compilación, lint y tests de cada servicio. Sin llamadas de pago.
7. **ADR iniciales** en `docs/adr/`: división en servicios, Java y Python, tools frente a MCP, Messages API frente a Agent SDK.

## Cómo encajan los servicios

| Servicio | Puerto | Comprobación de salud |
|---|---|---|
| `frontend` (nginx) | 4200 | `GET /` |
| `expedientes-service` | 8080 | `GET /actuator/health`, incluye la base de datos |
| `ia-service` | 8000 | `GET /health`, incluye la base de datos |
| `mcp-server` | 8001 | `GET /health` |
| PostgreSQL | 5432 | `pg_isready` |

- Todos los puertos se publican solo en `127.0.0.1`: en este bloque el MCP no tiene autenticación.
- El navegador habla solo con el frontend, así no hace falta CORS. `/api/` va a `expedientes-service` y `/ia/` a `ia-service`, quitando el prefijo. Lo hace nginx en Compose y `proxy.conf` en desarrollo.

## Configuración y secretos

- Antes del primer arranque se copia `.env.example` a `.env`. Los valores de ejemplo sirven tal cual, solo para desarrollo local.
- Si falta una variable obligatoria, Compose se detiene con un mensaje que dice cuál.
- `ANTHROPIC_API_KEY` es opcional en este bloque: todo arranca sin ella.
- El script que crea esquemas y usuarios solo se ejecuta con el volumen vacío. Para repetirlo hay que borrar el volumen (`docker compose down -v`), lo que elimina los datos.

## Orden de implementación

Cada paso empieza por su test.

1. Repositorio, `.env.example`, README y `CLAUDE.md`.
2. PostgreSQL en Compose, con esquemas, usuarios y una comprobación de permisos.
3. `expedientes-service`.
4. `ia-service` y `mcp-server`.
5. `frontend` con la página de estado y el proxy.
6. Compose completo, CI, ADR y verificación desde un clon limpio.

## Fuera de este bloque

Modelo de datos, login, generación de clientes desde OpenAPI (bloque 3) y cualquier uso del Agent SDK (bloque 1).

## Requisitos previos

- Docker: se usa Docker Desktop, que no requiere `sudo`. Solo monta carpetas compartidas con su máquina virtual: un clon bajo `/tmp` falla con `mounts denied`.
- JDK 25, Node 24, Python 3.14 y `uv` para desarrollar. Para arrancar basta Docker.
- Maven solo hizo falta una vez, para generar el wrapper.

## Criterios de aceptación

- Desde un clon limpio, tras copiar `.env.example` a `.env`, `docker compose up --build` deja todos los servicios sanos.
- La página de Angular muestra en verde `expedientes-service` e `ia-service`.
- Un cliente MCP lista y ejecuta `ping`.
- El usuario de base de datos de `ia-service` recibe un error de permisos al leer o escribir en el esquema `expedientes`, y al revés con `ia`.
- Los tests y el lint de cada servicio pasan en local.
- Ningún secreto real en el repositorio.

La CI queda escrita pero no se podrá comprobar hasta que haya un remoto en GitHub.

## Resultado (2026-12-31)

Los criterios se han comprobado desde un clon limpio, con las imágenes construidas sin caché y los volúmenes vacíos. Los tests (13) y el lint de cada servicio pasan en local. La CI no se ha ejecutado.

Añadido respecto al plan:

- `db/init/` crea los esquemas y usuarios; lo comparten Compose y los tests de Java.
- `scripts/` comprueba los permisos de la base de datos y el `ping` del MCP.
- La comprobación de salud de Java usa `bash`: la imagen JRE no trae `curl` ni `wget`.
- El `mcp-server` declara los nombres de host que acepta, como protección contra DNS rebinding.
- Swagger UI y el contrato OpenAPI (springdoc 3.3.1) en `expedientes-service`, adelantado del bloque 3. Sin autenticación hasta que exista el login.
