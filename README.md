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

Bloque 0 (base del repositorio): servicios vacíos que arrancan juntos. Todavía no hay lógica de negocio.
