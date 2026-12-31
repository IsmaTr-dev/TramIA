#!/bin/sh
# Se ejecuta solo al crear el volumen: un usuario propietario por esquema.
set -eu

psql -v ON_ERROR_STOP=1 --username "$POSTGRES_USER" --dbname "$POSTGRES_DB" \
  -v expedientes_password="$EXPEDIENTES_DB_PASSWORD" \
  -v ia_password="$IA_DB_PASSWORD" <<'SQL'
CREATE ROLE expedientes LOGIN PASSWORD :'expedientes_password';
CREATE ROLE ia LOGIN PASSWORD :'ia_password';

REVOKE ALL ON DATABASE tramia FROM PUBLIC;
GRANT CONNECT ON DATABASE tramia TO expedientes, ia;
REVOKE ALL ON SCHEMA public FROM PUBLIC;

CREATE SCHEMA expedientes AUTHORIZATION expedientes;
CREATE SCHEMA ia AUTHORIZATION ia;
ALTER ROLE expedientes SET search_path = expedientes;
ALTER ROLE ia SET search_path = ia;
SQL
