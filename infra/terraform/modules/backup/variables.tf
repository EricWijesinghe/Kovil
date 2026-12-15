variable "env" {
  type = string
}

variable "resource_arns" {
  type        = list(string)
  description = "Resources to back up daily (RDS instance ARN)."
}

variable "retention_days" {
  type        = number
  default     = 35
  description = "Matches RDS PITR window (ADR-040, docs/04-platform.md 12.5)."
}

# IAM permissions boundary for every role this module creates (KOVIL account: kovil-cost-guardrail, managed outside
# terraform). null = no boundary (legacy envs only).
variable "permissions_boundary_arn" {
  type    = string
  default = null
  validation {
    condition     = var.permissions_boundary_arn == null || can(regex("^arn:aws:iam::[0-9]{12}:policy/.+$", var.permissions_boundary_arn))
    error_message = "permissions_boundary_arn must be an IAM policy ARN."
  }
}
