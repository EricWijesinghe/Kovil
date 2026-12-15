data "aws_caller_identity" "current" {}

# Fresh accounts (KOVIL company account) create the GitHub OIDC provider here. Shared accounts keep it
# (create_github_oidc_provider = false: read it, never change it).
data "aws_iam_openid_connect_provider" "github" {
  count = var.create_github_oidc_provider ? 0 : 1
  url   = "https://token.actions.githubusercontent.com"
}

resource "aws_iam_openid_connect_provider" "github" {
  count           = var.create_github_oidc_provider ? 1 : 0
  url             = "https://token.actions.githubusercontent.com"
  client_id_list  = ["sts.amazonaws.com"]
  thumbprint_list = ["6938fd4d98bab03faadb97b34396831e3780aea1", "1c58a3a8518e8759bf075b76b750d4f2df264fcd"]
}

locals {
  github_oidc_provider_arn = var.create_github_oidc_provider ? aws_iam_openid_connect_provider.github[0].arn : data.aws_iam_openid_connect_provider.github[0].arn
}

locals {
  account_id = data.aws_caller_identity.current.account_id
  repo       = var.github_sub_prefix != "" ? var.github_sub_prefix : "repo:${var.github_repo}"
  # Each role trusts exactly the GitHub subject(s) that need it. Nothing trusts the bare repo.
  trust = {
    plan = ["${local.repo}:pull_request", "${local.repo}:environment:${var.apply_environment}"]
    # Apply and deploy only from a job in the approved GitHub environment (owner is the required reviewer).
    # The ADR-064 "any job on main" subject is gone: no push to main can apply infra or deploy (owner, 2026-12-13).
    apply  = ["${local.repo}:environment:${var.apply_environment}"]
    deploy = ["${local.repo}:environment:${var.deploy_environment}"]
    build  = ["${local.repo}:ref:refs/heads/main"]
  }
}

data "aws_iam_policy_document" "assume" {
  for_each = local.trust
  statement {
    actions = ["sts:AssumeRoleWithWebIdentity"]
    principals {
      type        = "Federated"
      identifiers = [local.github_oidc_provider_arn]
    }
    condition {
      test     = "StringEquals"
      variable = "token.actions.githubusercontent.com:aud"
      values   = ["sts.amazonaws.com"]
    }
    condition {
      test     = "StringEquals"
      variable = "token.actions.githubusercontent.com:sub"
      values   = each.value
    }
  }
}

data "aws_iam_policy_document" "state_access" {
  statement {
    actions   = ["s3:GetObject", "s3:PutObject", "s3:DeleteObject", "s3:ListBucket"]
    resources = [var.state_bucket_arn, "${var.state_bucket_arn}/*"]
  }
  statement {
    actions   = ["kms:Decrypt", "kms:Encrypt", "kms:GenerateDataKey"]
    resources = [var.state_kms_key_arn]
  }
}

# Plan: read-only across the account, plus state read and lock. Never writes resources.
resource "aws_iam_role" "plan" {
  name                 = "kovil-github-infra-plan"
  assume_role_policy   = data.aws_iam_policy_document.assume["plan"].json
  max_session_duration = 3600
  permissions_boundary = var.permissions_boundary_arn
}

resource "aws_iam_role_policy_attachment" "plan_readonly" {
  role       = aws_iam_role.plan.name
  policy_arn = "arn:aws:iam::aws:policy/ReadOnlyAccess"
}

resource "aws_iam_role_policy" "plan_state" {
  role   = aws_iam_role.plan.id
  policy = data.aws_iam_policy_document.state_access.json
}

# Plan refreshes the ALB origin secret (aws_secretsmanager_secret_version), which needs GetSecretValue. Only that secret.
data "aws_iam_policy_document" "plan_origin_secret" {
  statement {
    actions   = ["secretsmanager:GetSecretValue"]
    resources = ["arn:aws:secretsmanager:${var.region}:${local.account_id}:secret:kovil/*/origin-secret*"]
  }
}

resource "aws_iam_role_policy" "plan_origin_secret" {
  role   = aws_iam_role.plan.id
  policy = data.aws_iam_policy_document.plan_origin_secret.json
}

# Apply: only the `infrastructure` environment (owner approval). Scoped inline policy, no AdministratorAccess (policies.tf).
resource "aws_iam_role" "apply" {
  name                 = "kovil-github-infra-apply"
  assume_role_policy   = data.aws_iam_policy_document.assume["apply"].json
  max_session_duration = 3600
  permissions_boundary = var.permissions_boundary_arn
}

resource "aws_iam_role_policy_attachment" "apply_freeze" {
  count      = var.freeze_policy_arn == null ? 0 : 1
  role       = aws_iam_role.apply.name
  policy_arn = var.freeze_policy_arn
}

resource "aws_iam_role_policy" "apply" {
  role   = aws_iam_role.apply.id
  policy = data.aws_iam_policy_document.apply.json
}

resource "aws_iam_role_policy" "apply_state" {
  role   = aws_iam_role.apply.id
  policy = data.aws_iam_policy_document.state_access.json
}

# Deploy: the `production` environment only. Updates ECS services and pulls the digest-pinned image.
resource "aws_iam_role" "deploy" {
  name                 = "kovil-github-deploy-prod"
  assume_role_policy   = data.aws_iam_policy_document.assume["deploy"].json
  max_session_duration = 3600
  permissions_boundary = var.permissions_boundary_arn
}

resource "aws_iam_role_policy" "deploy" {
  role   = aws_iam_role.deploy.id
  policy = data.aws_iam_policy_document.deploy.json
}

# Build: main branch only. Pushes the sha-tagged image to ECR. No deploy rights.
resource "aws_iam_role" "build" {
  name                 = "kovil-github-build"
  assume_role_policy   = data.aws_iam_policy_document.assume["build"].json
  max_session_duration = 3600
  permissions_boundary = var.permissions_boundary_arn
}

resource "aws_iam_role_policy" "build" {
  role   = aws_iam_role.build.id
  policy = data.aws_iam_policy_document.build.json
}
