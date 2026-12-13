terraform {
  required_version = ">= 1.10"
  required_providers {
    aws        = { source = "hashicorp/aws", version = "~> 6.0" }
    cloudflare = { source = "cloudflare/cloudflare", version = "~> 5.0" }
  }
  # Account-specific bucket, created by infra/terraform/bootstrap for this account:
  #   terraform init -backend-config="bucket=kovil-tfstate-<account-id>"
  backend "s3" {
    key          = "envs/kovil-prod/terraform.tfstate"
    region       = "ap-northeast-2"
    encrypt      = true
    use_lockfile = true
  }
}

provider "aws" {
  region              = var.region
  allowed_account_ids = [var.aws_account_id]
  default_tags {
    tags = { Project = "KOVIL", env = "prod", stack = "kovil-prod", managed-by = "terraform" }
  }
}

# Reads CLOUDFLARE_API_TOKEN from the environment; never stored here.
provider "cloudflare" {}
