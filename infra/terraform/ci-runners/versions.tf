terraform {
  required_version = ">= 1.10"
  required_providers {
    aws    = { source = "hashicorp/aws", version = "~> 6.0" }
    random = { source = "hashicorp/random", version = "~> 3.6" }
  }
  # Bucket passed at init: terraform init -backend-config="bucket=kovil-tfstate-<account-id>"
  backend "s3" {
    key          = "ci-runners/terraform.tfstate"
    region       = "ap-northeast-2"
    encrypt      = true
    use_lockfile = true
  }
}

provider "aws" {
  region              = var.region
  allowed_account_ids = [var.aws_account_id]
  default_tags {
    tags = { Project = "KOVIL", env = "ci", managed-by = "terraform" }
  }
}
