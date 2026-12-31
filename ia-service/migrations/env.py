"""Migraciones del esquema `ia`."""

from alembic import context

from ia_service.db import motor

with motor().connect() as conexion:
    context.configure(connection=conexion, version_table_schema="ia")
    with context.begin_transaction():
        context.run_migrations()
