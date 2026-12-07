variable "aws_account_id" {
  type        = string
  description = "Account for this environment (nonprod or prod). No default (T19-03)."
}

variable "region" {
  type    = string
  default = "ap-northeast-2"
}

variable "vpc_cidr" {
  type = string
}

variable "single_nat_gateway" {
  type = bool
}

variable "db_instance_class" {
  type = string
}

variable "db_multi_az" {
  type = bool
}

variable "deletion_protection" {
  type = bool
}

variable "api_image" {
  type        = string
  description = "Digest-pinned API image reference."
}

variable "api_desired_count" {
  type = number
}

variable "certificate_arn" {
  type        = string
  description = "ACM certificate ARN in the region for the API host."
}

variable "cloudflare_zone_id" {
  type = string
}

variable "api_hostname" {
  type = string
}

variable "monthly_budget_usd" {
  type = number
}

variable "alert_emails" {
  type = list(string)
}
