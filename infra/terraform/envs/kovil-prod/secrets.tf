# One Secrets Manager secret (JSON object) instead of one secret per key: ~$0.40/mo total instead of ~$6/mo.
# Owner fills kovil/prod/app with a JSON object whose keys are the env names below (docs/runbooks/deploy-kovil-account.md).
# Env var names are unchanged from envs/prod/secrets.tf, so the backend config contract is identical.
locals {
  app_secret_keys = [
    "KOVIL_TOSS_SECRET_KEY",
    "KOVIL_TOSS_WEBHOOK_SECRET",
    "KOVIL_TOSS_PAYOUT_SECRET_KEY",
    "KOVIL_TOSS_PAYOUT_SECURITY_KEY",
    "SOLAPI_API_KEY",
    "SOLAPI_API_SECRET",
    "TURNSTILE_SECRET_KEY",
    "KOVIL_JWT_JWK",
    "KOVIL_DATA_KEY",
    "KOVIL_BLIND_INDEX_KEY",
    "JUSO_CONFM_KEY",
    "KOVIL_WEB_REVALIDATE_SECRET",
    "KOVIL_BOOTSTRAP_DEVELOPER_TOKEN",
    "EXPO_ACCESS_TOKEN",
    "KOVIL_AI_BEDROCK_CONFIG",
    "DELIVERY_TRACKER_CLIENT_ID",
    "DELIVERY_TRACKER_CLIENT_SECRET",
  ]

  # ECS "secrets" accepts "<secret-arn>:<json-key>::" to pull one field. Injected only after app_secrets_ready = true.
  app_secret_arns = var.app_secrets_ready ? {
    for k in local.app_secret_keys : k => "${aws_secretsmanager_secret.app.arn}:${k}::"
  } : {}
}

resource "aws_kms_key" "secrets" {
  description             = "kovil-prod-secrets"
  enable_key_rotation     = true
  deletion_window_in_days = 30
}

resource "aws_secretsmanager_secret" "app" {
  name                    = "kovil/prod/app"
  description             = "KOVIL app secrets as one JSON object (keys = env var names)"
  kms_key_id              = aws_kms_key.secrets.arn
  recovery_window_in_days = 30
}
