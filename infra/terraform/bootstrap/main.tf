# Terraform state bucket: KMS-encrypted, versioned, private. envs/* use it via -backend-config bucket=<output>.
module "state" {
  source = "../modules/s3-bucket"
  env    = "shared"
  name   = "tfstate"
}

module "ci" {
  source            = "../modules/ci-oidc"
  github_repo       = var.github_repo
  state_bucket_arn  = module.state.bucket_arn
  state_kms_key_arn = module.state.kms_key_arn
}
