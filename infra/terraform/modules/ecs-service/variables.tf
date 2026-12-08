variable "env" {
  type = string
}

variable "region" {
  type    = string
  default = "ap-northeast-2"
}

variable "vpc_id" {
  type = string
}

variable "database_security_group_id" {
  type        = string
  description = "RDS security group; the task SG gets 5432 access to it."
}

variable "public_subnet_ids" {
  type = list(string)
}

variable "private_subnet_ids" {
  type = list(string)
}

variable "image" {
  type        = string
  description = "Digest-pinned image reference (ADR-025); never a mutable tag."
}

variable "container_port" {
  type    = number
  default = 8080
}

variable "cpu" {
  type    = number
  default = 512
}

variable "memory" {
  type    = number
  default = 1024
}

variable "desired_count" {
  type        = number
  description = "1 in dev/stg/uat, 2+ across AZs in prod (ADR-024)."
}

variable "health_check_path" {
  type    = string
  default = "/actuator/health/readiness"
}

variable "certificate_arn" {
  type        = string
  description = "ACM certificate ARN for the ALB HTTPS listener."
}

variable "ingress_cidr_blocks" {
  type        = list(string)
  description = "Cloudflare edge IPv4 ranges allowed to reach the ALB (ADR-021)."
}

variable "environment" {
  type        = map(string)
  default     = {}
  description = "Non-secret runtime config."
}

variable "secret_arns" {
  type        = map(string)
  default     = {}
  description = "Env var name -> Secrets Manager ARN injected at task start."
}

variable "deletion_protection" {
  type    = bool
  default = true
}

variable "container_name" {
  type    = string
  default = "api"
}

variable "autoscaling_min" {
  type    = number
  default = 2
}

variable "autoscaling_max" {
  type    = number
  default = 10
}

variable "autoscaling_cpu_target" {
  type    = number
  default = 60
}
