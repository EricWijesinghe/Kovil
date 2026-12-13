# Run once per AWS account by the owner with admin credentials (scripts/deploy-first-time.sh).
# Single-account first deploy (docs/DEPLOY.md). Organizations split is a later ADR step.

# Terraform state bucket: KMS-encrypted, versioned, public access blocked. envs/* use it via -backend-config bucket=<output>.
module "state" {
  source = "../modules/s3-bucket"
  env    = "shared"
  name   = "tfstate"
  # Owner-specified name; the account id is part of it.
  bucket_name = "kovil-tfstate-${var.aws_account_id}"
}

module "ci" {
  source              = "../modules/ci-oidc"
  github_repo         = var.github_repo
  github_sub_prefix   = "repo:EricWijesinghe@48539716/Kovil@1486934383"
  state_bucket_arn    = module.state.bucket_arn
  state_kms_key_arn   = module.state.kms_key_arn
  region              = var.region
  ecr_repository_name = var.ecr_repository_name
  # Fresh company account: no GitHub OIDC provider yet. Set false for an account that already has one.
  create_github_oidc_provider = var.create_github_oidc_provider
  permissions_boundary_arn    = data.aws_iam_policy.boundary.arn
  protected_resource_arns     = var.protected_resource_arns
  protected_vpc_arns          = var.protected_vpc_arns
  freeze_policy_arn           = var.freeze_policy_arn
}

# Image registry for kovil-api. Tags are immutable: build pushes sha-tagged images only (build.yml).
resource "aws_ecr_repository" "api" {
  name                 = var.ecr_repository_name
  image_tag_mutability = "IMMUTABLE"
  force_delete         = false
  image_scanning_configuration {
    scan_on_push = true
  }
  encryption_configuration {
    encryption_type = "AES256"
  }
}

resource "aws_ecr_lifecycle_policy" "api" {
  repository = aws_ecr_repository.api.name
  policy = jsonencode({
    rules = [{
      rulePriority = 1
      description  = "Keep the most recent 30 images (rollback targets; ~150 MB unique layer each, ~$0.45/mo)"
      selection = {
        tagStatus   = "any"
        countType   = "imageCountMoreThan"
        countNumber = 30
      }
      action = { type = "expire" }
    }]
  })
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
