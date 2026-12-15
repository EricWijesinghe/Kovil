variable "env" {
  type = string
}

variable "vpc_id" {
  type = string
}

variable "private_subnet_ids" {
  type = list(string)
}

variable "instance_class" {
  type        = string
  description = "e.g. db.t4g.micro for dev (ADR-024)."
}

variable "multi_az" {
  type    = bool
  default = false
}

variable "allocated_storage_gb" {
  type    = number
  default = 20
}

variable "max_allocated_storage_gb" {
  type    = number
  default = 100
}

variable "backup_retention_days" {
  type    = number
  default = 14
}

variable "deletion_protection" {
  type    = bool
  default = true
}

variable "read_replica_count" {
  type        = number
  default     = 0
  description = "RDS read replicas of the writer. 0 = none (app runs single DataSource)."
}

variable "read_replica_instance_class" {
  type        = string
  default     = null
  description = "Defaults to instance_class."
}

variable "kms_key_arn" {
  type        = string
  default     = null
  description = "Existing CMK to encrypt with (one shared key per stack saves $1-3/month per key). Null = create a dedicated key."
}
