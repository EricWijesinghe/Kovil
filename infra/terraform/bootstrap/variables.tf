variable "aws_account_id" {
  type        = string
  description = "Target account (the owner's single account for the first deploy). No default on purpose (T19-03)."
}

variable "region" {
  type    = string
  default = "ap-northeast-2"
}

variable "github_repo" {
  type        = string
  description = "owner/name allowed to assume the CI roles."
}

variable "ecr_repository_name" {
  type    = string
  default = "kovil-api"
}

variable "create_github_oidc_provider" {
  type        = bool
  default     = false
  description = "KOVIL account 088146583376 already has token.actions.githubusercontent.com (seen 2026-12-14). True only for an account without one."
}

# Unmanaged workloads already running in the KOVIL account (runbook "existing" line). The apply role may never change them.
variable "protected_resource_arns" {
  type = list(string)
  default = [
    "arn:aws:rds:ap-northeast-2:088146583376:db:kovil-prod-mysql",
    "arn:aws:rds:ap-northeast-2:088146583376:pg:kovil-prod-mysql84",
    "arn:aws:rds:ap-northeast-2:088146583376:subgrp:wjf-prod-*",
    "arn:aws:rds:ap-northeast-2:088146583376:pg:wjf-prod-*",
    "arn:aws:elasticache:ap-northeast-2:088146583376:replicationgroup:wjf-prod-*",
    "arn:aws:elasticache:ap-northeast-2:088146583376:cluster:wjf-prod-*",
    "arn:aws:elasticache:ap-northeast-2:088146583376:subnetgroup:wjf-prod-*",
    "arn:aws:ec2:ap-northeast-2:088146583376:instance/*",
    "arn:aws:ec2:ap-northeast-2:088146583376:vpc/vpc-051fc30ab9ab6d40d",
    "arn:aws:rds:ap-northeast-2:088146583376:snapshot:*kovil-prod-mysql*",
    "arn:aws:rds:ap-northeast-2:088146583376:snapshot:*wjf-prod*",
    "arn:aws:kms:ap-northeast-2:088146583376:alias/wjf-prod-*",
    "arn:aws:ecr:ap-northeast-2:088146583376:repository/wjf-prod/*",
  ]
}

# Cost guardrail (kovil-cost-guardrail) is created and protected outside terraform by the account owner. Every IAM role
# terraform creates uses it as its permissions boundary. A boundary only grants what it Allows, so a deny-only policy
# would leave every role with no permissions: refuse to plan until it carries an Allow statement.
variable "permissions_boundary_arn" {
  type        = string
  default     = "arn:aws:iam::088146583376:policy/kovil-cost-guardrail"
  description = "Permissions boundary for every IAM role terraform creates (KOVIL cost guardrail; not managed here)."
  validation {
    condition     = can(regex("^arn:aws:iam::[0-9]{12}:policy/.+$", var.permissions_boundary_arn))
    error_message = "permissions_boundary_arn must be an IAM policy ARN."
  }
}

variable "protected_vpc_arns" {
  type        = list(string)
  default     = ["arn:aws:ec2:ap-northeast-2:088146583376:vpc/vpc-051fc30ab9ab6d40d"]
  description = "VPCs of unmanaged workloads (wjf-prod-vpc): the apply role may not change anything inside them."
}

variable "freeze_policy_arn" {
  type        = string
  default     = "arn:aws:iam::088146583376:policy/kovil-cost-hard-stop"
  description = "Owner's spend-freeze policy, attached permanently to the apply role (not managed here)."
}
