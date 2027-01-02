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

La aplicación queda en <http://localhost:4200>, con el buscador de expedientes y el alta manual. Solo hace falta Docker.

Para no empezar de cero, con el sistema en marcha se pueden cargar doce expedientes sintéticos, repartidos por las cuatro fases (solo hace falta `python3`):

```bash
python3 scripts/poblar.py
```

Salen de [scripts/datos/expedientes.json](scripts/datos/expedientes.json), que se puede editar. Repetir la carga no duplica nada. No hay borrado de expedientes: para vaciarlos, `docker compose down -v`.

La API se puede explorar con Swagger UI en <http://localhost:8080/swagger-ui.html>.

Para desarrollar y ejecutar los tests: JDK 25, Node 24, Python 3.14 con `uv`. Los comandos están en [CLAUDE.md](CLAUDE.md).

## Estado

Bloque 4 (interfaz): se crean y se encuentran expedientes. La API ya los tramita hasta el cierre; el escritorio de tramitación llega en el bloque 5.

No hay login. Cada módulo llama con su clave (ver `.env.example`); en Swagger UI se introduce con el botón "Authorize".

Si tu `.env` es anterior, añádele las variables `CLAVE_` de `.env.example`, o Compose no arranca.

Si ya habías arrancado el proyecto antes del bloque 2, añade a tu `.env` la variable `EXPEDIENTES_ADMIN_DB_PASSWORD` de `.env.example` y recrea la base de datos, lo que borra sus datos:

```bash
docker compose down -v
```
