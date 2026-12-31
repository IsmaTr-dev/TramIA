# ADR 0001: división en servicios

Estado: aceptada (2026-12-31)

## Contexto

El proyecto debe enseñar una frontera clara entre el dominio y la IA, y seguir siendo sencillo de explicar.

## Decisión

Un monorepo con tres servicios (`expedientes-service`, `ia-service`, `mcp-server`), una SPA y un único PostgreSQL con un esquema y un usuario por servicio con datos (`expedientes` e `ia`). `ia-service` solo cambia expedientes a través de la API.

## Alternativas

- **Un solo servicio:** más simple, pero el límite entre la IA y las reglas sería solo una convención.
- **Dos bases de datos:** más aislamiento a cambio de más configuración, sin ventaja para una sola instancia.
- **Un solo esquema:** cualquier consulta mal escrita podría saltarse las reglas del dominio.

## Consecuencias

- El permiso lo impone la base de datos; `scripts/verificar-permisos.sh` lo comprueba.
- No hay claves foráneas ni transacciones entre esquemas: las escrituras aprobadas necesitan `Idempotency-Key`.
- Hay dos herramientas de migración: Flyway y Alembic.
