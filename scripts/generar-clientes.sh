#!/usr/bin/env bash
# Regenera los clientes de Angular y Python a partir de contrato/expedientes.json.
# No se editan a mano. Requiere Java, Node (npm ci en frontend) y uv.
set -euo pipefail
cd "$(dirname "$0")/.."
raiz="$PWD"
contrato="$raiz/contrato/expedientes.json"

# Angular: la versión del generador está en frontend/openapitools.json
(
  cd frontend
  rm -rf src/app/api
  npx --no-install openapi-generator-cli generate \
    -i "$contrato" -g typescript-angular -o src/app/api >/dev/null
  rm -f src/app/api/{git_push.sh,.gitignore,README.md}
)

# Python: una copia en cada servicio, porque cada imagen solo ve su carpeta
for destino in ia-service/src/ia_service mcp-server/src/mcp_server; do
  rm -rf "$destino/expedientes_api"
  uvx --from openapi-python-client==0.30.0 --with ruff==0.17.8 \
    openapi-python-client generate \
    --path "$contrato" --output-path "$destino/expedientes_api" \
    --config scripts/openapi-python-client.yml --meta none
done
