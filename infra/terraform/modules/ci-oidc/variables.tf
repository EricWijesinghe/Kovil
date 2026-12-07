variable "github_repo" {
  type        = string
  description = "owner/name allowed to assume the roles."
}

variable "state_bucket_arn" {
  type        = string
  description = "Terraform state bucket the plan role must read and lock."
}

variable "state_kms_key_arn" {
  type        = string
  description = "KMS key that encrypts the state bucket."
}
