#!/usr/bin/env bash
# Pruebas de extremo a extremo: levanta un sistema aparte, con la base de datos vacía, y lo
# borra al acabar. Los argumentos pasan a Playwright: ./scripts/e2e.sh --headed
set -euo pipefail
cd "$(dirname "$0")/.."

# Con las claves de ejemplo basta, y así la API key real no entra en las pruebas
export ANTHROPIC_API_KEY=
compose=(docker compose --env-file .env.example -p tramia-e2e
  -f docker-compose.yml -f docker-compose.e2e.yml)

trap '"${compose[@]}" down --volumes' EXIT
"${compose[@]}" up --build --wait frontend

(cd frontend && npx playwright test "$@")
