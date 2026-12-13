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

# One CMK for the whole stack (logs, RDS storage + master secret, S3 media, SQS, app and tunnel secrets).
# Each CMK is $1/month plus $1 per rotation for the first two rotations, so one key instead of seven saves $6-18/month.
# Services use it through IAM (root statement); CloudWatch Logs needs its own service grant.
data "aws_caller_identity" "current" {}

data "aws_iam_policy_document" "stack_kms" {
  statement {
    sid       = "RootAccount"
    actions   = ["kms:*"]
    resources = ["*"]
    principals {
      type        = "AWS"
      identifiers = ["arn:aws:iam::${data.aws_caller_identity.current.account_id}:root"]
    }
  }
  statement {
    sid       = "CloudWatchLogs"
    actions   = ["kms:Encrypt*", "kms:Decrypt*", "kms:ReEncrypt*", "kms:GenerateDataKey*", "kms:DescribeKey"]
    resources = ["*"]
    principals {
      type        = "Service"
      identifiers = ["logs.${var.region}.amazonaws.com"]
    }
    condition {
      test     = "ArnLike"
      variable = "kms:EncryptionContext:aws:logs:arn"
      values   = ["arn:aws:logs:${var.region}:${data.aws_caller_identity.current.account_id}:log-group:/kovil/*"]
    }
  }
}

resource "aws_kms_key" "stack" {
  description             = "kovil-prod (shared stack key)"
  enable_key_rotation     = true
  deletion_window_in_days = 30
  policy                  = data.aws_iam_policy_document.stack_kms.json
}

resource "aws_kms_alias" "stack" {
  name          = "alias/kovil-prod"
  target_key_id = aws_kms_key.stack.key_id
}

resource "aws_secretsmanager_secret" "app" {
  name                    = "kovil/prod/app"
  description             = "KOVIL app secrets as one JSON object (keys = env var names)"
  kms_key_id              = aws_kms_key.stack.arn
  recovery_window_in_days = 30
}

data "aws_iam_policy" "boundary" {
  arn = var.permissions_boundary_arn
  lifecycle {
    postcondition {
      condition = anytrue([
        for st in flatten([jsondecode(self.policy).Statement]) :
        st.Effect == "Allow" && contains(flatten([try(st.Action, [])]), "*") && contains(flatten([try(st.Resource, [])]), "*") && try(st.Condition, null) == null
      ])
      error_message = "The permissions boundary has no unconditional Allow * on *; every role would be powerless. Add one to the guardrail policy (owner) before applying."
    }
  }
}
