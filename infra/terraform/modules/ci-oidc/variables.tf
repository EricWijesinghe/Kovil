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
