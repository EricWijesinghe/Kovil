# Start the local stack (compose/compose.yaml). -SelfCheck validates config and mocks without starting containers.
param([switch]$SelfCheck)
$ErrorActionPreference = 'Stop'

$root = Split-Path -Parent $PSScriptRoot
$composeFile = Join-Path $root 'compose/compose.yaml'

if ($SelfCheck) {
    docker compose -f $composeFile config -q
    if ($LASTEXITCODE -ne 0) { throw 'compose config is invalid' }
    Get-ChildItem (Join-Path $root 'mocks/wiremock/mappings') -Filter *.json |
        ForEach-Object { Get-Content $_.FullName -Raw | ConvertFrom-Json | Out-Null }
    Write-Output 'dev-up self-check ok'
    exit 0
}

docker compose -f $composeFile up -d --wait --wait-timeout 120
if ($LASTEXITCODE -ne 0) { throw 'compose up failed' }
Write-Output 'PostgreSQL 127.0.0.1:5432 | MinIO 9000 (console 9001) | Valkey 6379 | ElasticMQ 9324 | Mailpit SMTP 1025 UI 8025 | WireMock 8089'
