# compose

Local stack: PostgreSQL 17, MinIO (bucket `kovil-media-local`), Valkey 8, ElasticMQ (SQS), Mailpit, WireMock (`mocks/`).

Run: `scripts/dev-up.sh` or `scripts/dev-up.ps1`. Validate without starting: `docker compose -f compose/compose.yaml config -q`.

Fixed host ports (127.0.0.1): 5432 PostgreSQL, 9000/9001 MinIO, 6379 Valkey, 9324/9325 ElasticMQ, 1025/8025 Mailpit, 8089 WireMock.
Credentials are local placeholders; override via `.env` using the variable names in `.env.example`.
