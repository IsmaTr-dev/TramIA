#!/usr/bin/env bash
# Comprueba que cada usuario de base de datos solo puede tocar su esquema.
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

for propio in expedientes ia; do
  [[ $propio == expedientes ]] && ajeno=ia || ajeno=expedientes
  tabla="$propio.prueba_permisos"

  permitido "$propio crea en su esquema" "$propio" "CREATE TABLE IF NOT EXISTS $tabla (id int)"
  permitido "$propio escribe en su esquema" "$propio" "INSERT INTO $tabla VALUES (1)"
  denegado "$ajeno no lee $propio" "$ajeno" "SELECT * FROM $tabla"
  denegado "$ajeno no escribe en $propio" "$ajeno" "INSERT INTO $tabla VALUES (2)"
  denegado "$ajeno no crea en $propio" "$ajeno" "CREATE TABLE $propio.intrusa (id int)"
  denegado "$propio no crea en public" "$propio" "CREATE TABLE public.intrusa (id int)"
  permitido "$propio limpia la prueba" "$propio" "DROP TABLE $tabla"
done

if ((fallos > 0)); then
  echo "$fallos comprobaciones fallidas"
  exit 1
fi
echo "Permisos correctos"
