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
