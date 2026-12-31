#!/bin/sh
# Se ejecuta solo al crear el volumen: un propietario por esquema. En expedientes, además, la
# aplicación usa otro usuario que no es dueño de nada, para que no pueda alterar la auditoría.
# Sus permisos sobre cada tabla los conceden las migraciones.
set -eu

psql -v ON_ERROR_STOP=1 --username "$POSTGRES_USER" --dbname "$POSTGRES_DB" \
  -v expedientes_admin_password="$EXPEDIENTES_ADMIN_DB_PASSWORD" \
  -v expedientes_password="$EXPEDIENTES_DB_PASSWORD" \
  -v ia_password="$IA_DB_PASSWORD" <<'SQL'
CREATE ROLE expedientes_admin LOGIN PASSWORD :'expedientes_admin_password';
CREATE ROLE expedientes LOGIN PASSWORD :'expedientes_password';
CREATE ROLE ia LOGIN PASSWORD :'ia_password';

REVOKE ALL ON DATABASE tramia FROM PUBLIC;
GRANT CONNECT ON DATABASE tramia TO expedientes_admin, expedientes, ia;
REVOKE ALL ON SCHEMA public FROM PUBLIC;

CREATE SCHEMA expedientes AUTHORIZATION expedientes_admin;
GRANT USAGE ON SCHEMA expedientes TO expedientes;
CREATE SCHEMA ia AUTHORIZATION ia;
ALTER ROLE expedientes_admin SET search_path = expedientes;
ALTER ROLE expedientes SET search_path = expedientes;
ALTER ROLE ia SET search_path = ia;
SQL
