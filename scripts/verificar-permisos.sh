#!/usr/bin/env bash
# Comprueba que cada usuario de base de datos solo puede tocar su esquema, y que el de
# expedientes-service no puede crear tablas.
# Requiere PostgreSQL en marcha: docker compose up -d --wait postgres
set -euo pipefail
cd "$(dirname "$0")/.."

fallos=0

ejecutar() { # usuario, sql
  docker compose exec -T postgres psql -v ON_ERROR_STOP=1 -q -U "$1" -d tramia -c "$2" 2>&1
}

permitido() { # descripción, usuario, sql
  if salida=$(ejecutar "$2" "$3"); then
    echo "ok    $1"
  else
    echo "FALLO $1: $salida"
    fallos=$((fallos + 1))
  fi
}

denegado() { # descripción, usuario, sql
  if salida=$(ejecutar "$2" "$3"); then
    echo "FALLO $1: se ha permitido"
    fallos=$((fallos + 1))
  elif [[ $salida == *"permission denied"* ]]; then
    echo "ok    $1"
  else
    echo "FALLO $1: error inesperado: $salida"
    fallos=$((fallos + 1))
  fi
}

for esquema in expedientes ia; do
  # expedientes lo crea su dueño; la aplicación usa otro usuario
  if [[ $esquema == expedientes ]]; then
    dueno=expedientes_admin ajeno=ia
  else
    dueno=ia ajeno=expedientes
  fi
  tabla="$esquema.prueba_permisos"

  permitido "$dueno crea en su esquema" "$dueno" "CREATE TABLE IF NOT EXISTS $tabla (id int)"
  permitido "$dueno escribe en su esquema" "$dueno" "INSERT INTO $tabla VALUES (1)"
  denegado "$ajeno no lee $esquema" "$ajeno" "SELECT * FROM $tabla"
  denegado "$ajeno no escribe en $esquema" "$ajeno" "INSERT INTO $tabla VALUES (2)"
  denegado "$ajeno no crea en $esquema" "$ajeno" "CREATE TABLE $esquema.intrusa (id int)"
  denegado "$dueno no crea en public" "$dueno" "CREATE TABLE public.intrusa (id int)"
  permitido "$dueno limpia la prueba" "$dueno" "DROP TABLE $tabla"
done

denegado "la aplicación no crea en expedientes" expedientes "CREATE TABLE expedientes.intrusa (id int)"
denegado "la aplicación no crea en public" expedientes "CREATE TABLE public.intrusa (id int)"

if ((fallos > 0)); then
  echo "$fallos comprobaciones fallidas"
  exit 1
fi
echo "Permisos correctos"
