variable "github_repo" {
  type        = string
  description = "owner/name allowed to assume the roles."
}

# Set when the repo uses immutable OIDC subjects (repo:<owner>@<owner_id>/<name>@<repo_id>). Empty = classic subject.
variable "github_sub_prefix" {
  type    = string
  default = ""
}

variable "state_bucket_arn" {
  type        = string
  description = "Terraform state bucket the plan and apply roles must read and lock."
}

variable "state_kms_key_arn" {
  type        = string
  description = "KMS key that encrypts the state bucket."
}

variable "region" {
  type    = string
  default = "ap-northeast-2"
}

variable "stack_prefix" {
  type        = string
  default     = "kovil-prod"
  description = "Name prefix of the stack's resources (roles, queues, buckets, ECS names). Apply role is limited to it."
}

variable "secrets_prefix" {
  type        = string
  default     = "kovil/prod"
  description = "Secrets Manager name prefix the stack manages."
}

variable "ecr_repository_name" {
  type    = string
  default = "kovil-api"
}

variable "ecs_service_names" {
  type        = list(string)
  default     = ["kovil-prod-api"]
  description = "ECS services the deploy role may update (release workflow)."
}

variable "apply_environment" {
  type        = string
  default     = "infrastructure"
  description = "GitHub environment (owner approval) whose jobs may assume the plan and apply roles."
}

variable "deploy_environment" {
  type        = string
  default     = "production"
  description = "GitHub environment whose jobs may assume the deploy role."
}

variable "create_github_oidc_provider" {
  type        = bool
  default     = false
  description = "Create the account-wide GitHub OIDC provider. Only for accounts that do not have one yet (not DODA's shared account)."
}

# IAM permissions boundary for every role this module creates (KOVIL account: kovil-cost-guardrail, managed outside
# terraform). Required: the apply role's IAM grants are conditioned on it.
variable "permissions_boundary_arn" {
  type = string
  validation {
    condition     = can(regex("^arn:aws:iam::[0-9]{12}:policy/.+$", var.permissions_boundary_arn))
    error_message = "permissions_boundary_arn must be an IAM policy ARN."
  }
}

# Owner's spend-freeze policy (kovil-cost-hard-stop, managed outside terraform). Attached permanently to the apply role,
# so the infra-apply workflow can never create or start billable resources; the owner applies locally during go-live.
variable "freeze_policy_arn" {
  type    = string
  default = null
}

# VPCs of workloads this stack does not manage: EC2 changes inside them are denied (ec2:Vpc condition).
variable "protected_vpc_arns" {
  type    = list(string)
  default = []
}
# ARNs of workloads in the same account that this stack must never change (explicit Deny on the apply role).
variable "protected_resource_arns" {
  type    = list(string)
  default = []
}
