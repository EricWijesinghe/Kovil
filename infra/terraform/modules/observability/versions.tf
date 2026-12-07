terraform {
  required_version = ">= 1.10"
  required_providers {
    aws = {
      source  = "hashicorp/aws"
      version = "~> 6.0"
      # Billing metrics only exist in us-east-1; the caller passes the alias.
      configuration_aliases = [aws.us_east_1]
    }
  }
}
