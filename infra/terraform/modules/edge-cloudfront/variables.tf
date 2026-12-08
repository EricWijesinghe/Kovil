variable "env" {
  type = string
}

variable "origin_domain_name" {
  type        = string
  description = "Internal ALB DNS name."
}

variable "alb_arn" {
  type        = string
  description = "Internal ALB ARN for the VPC origin."
}

variable "origin_secret" {
  type        = string
  sensitive   = true
  description = "Sent as X-Origin-Secret; must match the ALB listener rule."
}
