# App secrets: containers only. Values are put by the owner (docs/DEPLOY.md, "Secrets"). Key = secret name under kovil/prod/.
locals {
  app_secrets = {
    "toss-secret-key"           = { env = "KOVIL_TOSS_SECRET_KEY", note = "Toss Payments secret API key" }
    "toss-webhook-secret"       = { env = "KOVIL_TOSS_WEBHOOK_SECRET", note = "Toss webhook signing secret" }
    "toss-payout-secret-key"    = { env = "KOVIL_TOSS_PAYOUT_SECRET_KEY", note = "Toss payout (지급대행) secret key" }
    "toss-payout-security-key"  = { env = "KOVIL_TOSS_PAYOUT_SECURITY_KEY", note = "Toss payout security key, 64 hex" }
    "solapi-api-key"            = { env = "SOLAPI_API_KEY", note = "SOLAPI API key (env name to confirm vs app config)" }
    "solapi-api-secret"         = { env = "SOLAPI_API_SECRET", note = "SOLAPI API secret (env name to confirm)" }
    "turnstile-secret-key"      = { env = "TURNSTILE_SECRET_KEY", note = "Cloudflare Turnstile secret" }
    "jwt-jwk"                   = { env = "KOVIL_JWT_JWK", note = "JWT signing key as JWK JSON (private)" }
    "data-key"                  = { env = "KOVIL_DATA_KEY", note = "AES-256 field-encryption key, 64 hex (ADR-039)" }
    "blind-index-key"           = { env = "KOVIL_BLIND_INDEX_KEY", note = "HMAC key for blind indexes (ADR-039)" }
    "juso-confm-key"            = { env = "JUSO_CONFM_KEY", note = "juso (도로명주소) API confirm key" }
    "web-revalidate-secret"     = { env = "KOVIL_WEB_REVALIDATE_SECRET", note = "Shared with apps/web REVALIDATE_SECRET" }
    "bootstrap-developer-token" = { env = "KOVIL_BOOTSTRAP_DEVELOPER_TOKEN", note = "DEVELOPER bootstrap token (disarmed unless set)" }
    "expo-access-token"         = { env = "EXPO_ACCESS_TOKEN", note = "Expo push access token (env name to confirm)" }
    "bedrock-config"            = { env = "KOVIL_AI_BEDROCK_CONFIG", note = "Bedrock model/profile config JSON (format to confirm)" }
  }

  # Injected into ECS only after the owner fills the values and sets app_secrets_ready = true.
  # Before that, a secret with no version makes the task fail to start.
  app_secret_arns = var.app_secrets_ready ? { for k, v in local.app_secrets : v.env => aws_secretsmanager_secret.app[k].arn } : {}
}

resource "aws_kms_key" "secrets" {
  description             = "kovil-prod-secrets"
  enable_key_rotation     = true
  deletion_window_in_days = 30
}

resource "aws_secretsmanager_secret" "app" {
  for_each                = local.app_secrets
  name                    = "kovil/prod/${each.key}"
  description             = each.value.note
  kms_key_id              = aws_kms_key.secrets.arn
  recovery_window_in_days = 30
}
