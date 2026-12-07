terraform {
  required_version = ">= 1.10"
  required_providers {
    aws = { source = "hashicorp/aws", version = "~> 6.0" }
  }
  # Local state on purpose: this runs once per AWS account before a remote backend exists. Never commit *.tfstate.
}

provider "aws" {
  region              = var.region
  allowed_account_ids = [var.aws_account_id]
  default_tags {
    tags = { project = "kovil", managed-by = "terraform", stack = "bootstrap" }
  }
}
