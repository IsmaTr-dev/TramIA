# TramIA

Tramitador de expedientes con asistente de IA: proyecto de portfolio con datos sintéticos.

El alcance y las decisiones están en [docs/plan.md](docs/plan.md).

## Arranque

```bash
cp .env.example .env
```

```bash
docker compose up --build
```

La aplicación queda en <http://localhost:4200> y muestra el estado de los servicios. Solo hace falta Docker.

La API se puede explorar con Swagger UI en <http://localhost:8080/swagger-ui.html>.

Para desarrollar y ejecutar los tests: JDK 25, Node 24, Python 3.14 con `uv`. Los comandos están en [CLAUDE.md](CLAUDE.md).

## Estado

Bloque 3 (API): un expediente se tramita del alta al cierre por HTTP. Todavía no hay interfaz para hacerlo.

No hay login. Cada módulo llama con su clave (ver `.env.example`); en Swagger UI se introduce con el botón "Authorize".

Si tu `.env` es anterior, añádele las variables `CLAVE_` de `.env.example`, o Compose no arranca.

Si ya habías arrancado el proyecto antes del bloque 2, añade a tu `.env` la variable `EXPEDIENTES_ADMIN_DB_PASSWORD` de `.env.example` y recrea la base de datos, lo que borra sus datos:

```bash
docker compose down -v
```
