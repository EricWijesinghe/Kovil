terraform {
  required_version = ">= 1.10"
  required_providers {
    aws        = { source = "hashicorp/aws", version = "~> 6.0" }
    cloudflare = { source = "cloudflare/cloudflare", version = "~> 5.0" }
  }
  # Bucket is per AWS account (kovil-shared-tfstate-<account>) and is passed at init:
  #   terraform init -backend-config="bucket=kovil-shared-tfstate-<account-id>"
  backend "s3" {
    key          = "envs/prod/terraform.tfstate"
    region       = "ap-northeast-2"
    encrypt      = true
    use_lockfile = true
  }
}

provider "aws" {
  region              = var.region
  allowed_account_ids = [var.aws_account_id]
  default_tags {
    tags = { project = "kovil", env = "prod", managed-by = "terraform" }
  }
}

provider "aws" {
  alias               = "us_east_1"
  region              = "us-east-1"
  allowed_account_ids = [var.aws_account_id]
  default_tags {
    tags = { project = "kovil", env = "prod", managed-by = "terraform" }
  }
}

# Reads CLOUDFLARE_API_TOKEN from the environment; never stored here.
provider "cloudflare" {}
