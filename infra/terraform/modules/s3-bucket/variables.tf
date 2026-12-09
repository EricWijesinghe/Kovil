variable "env" {
  type        = string
  description = "Environment name; part of the bucket name."
}

variable "name" {
  type        = string
  description = "Short purpose, e.g. media or tfstate."
}

variable "noncurrent_version_expiration_days" {
  type        = number
  default     = 30
  description = "Days before noncurrent object versions expire."
}

variable "bucket_name" {
  type        = string
  default     = null
  description = "Exact bucket name override (state bucket: kovil-tfstate-<account>). Null = kovil-<env>-<name>-<account>."
}
