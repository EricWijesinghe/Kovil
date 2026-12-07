#!/usr/bin/env bash
# Start the local stack (compose/compose.yaml). --self-check validates config and mocks without starting containers.
set -euo pipefail

ROOT="$(cd "$(dirname "$0")/.." && pwd)"
COMPOSE_FILE="$ROOT/compose/compose.yaml"

if [[ "${1:-}" == "--self-check" ]]; then
  docker compose -f "$COMPOSE_FILE" config -q
  for mapping in "$ROOT"/mocks/wiremock/mappings/*.json; do
    python3 -m json.tool "$mapping" >/dev/null
  done
  echo "dev-up self-check ok"
  exit 0
fi

docker compose -f "$COMPOSE_FILE" up -d --wait --wait-timeout 120
echo "PostgreSQL 127.0.0.1:5432 | MinIO 9000 (console 9001) | Valkey 6379 | ElasticMQ 9324 | Mailpit SMTP 1025 UI 8025 | WireMock 8089"
