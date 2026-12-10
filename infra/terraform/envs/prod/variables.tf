variable "aws_account_id" {
  type        = string
  description = "Account for this stack. Passed by scripts/deploy-first-time.sh from sts (checked against KOVIL_AWS_ACCOUNT_ID). No default (T19-03)."
}

variable "region" {
  type    = string
  default = "ap-northeast-2"
}

variable "vpc_cidr" {
  type        = string
  description = "Must not overlap other VPCs in the shared account (currently 10.40/16, 10.50/16, 172.31/16)."
}

variable "enable_nat" {
  type        = bool
  default     = true
  description = "Single managed NAT gateway (AZ a). Needed for vendor egress: Toss, SOLAPI, Expo, juso."
}

variable "db_instance_class" {
  type    = string
  default = "db.t4g.small"
}

variable "db_multi_az" {
  type    = bool
  default = true
}

variable "backup_retention_days" {
  type    = number
  default = 35
}

variable "deletion_protection" {
  type    = bool
  default = true
}

variable "cache_node_type" {
  type    = string
  default = "cache.t4g.micro"
}

variable "api_image" {
  type        = string
  description = "Digest-pinned API image (sha256 from the build workflow ECR push). Never a tag."
}

variable "api_desired_count" {
  type    = number
  default = 2
}

variable "api_cpu" {
  type    = number
  default = 1024
}

variable "api_memory" {
  type    = number
  default = 2048
}

variable "worker_desired_count" {
  type    = number
  default = 1
}

variable "worker_max_count" {
  type    = number
  default = 4
}

variable "worker_cpu" {
  type    = number
  default = 512
}

variable "worker_memory" {
  type    = number
  default = 1024
}

variable "juso_base_url" {
  type        = string
  description = "juso (도로명주소) API endpoint. Confirm against the juso contract."
}

variable "app_secrets_ready" {
  type        = bool
  default     = false
  description = "Set true only after every kovil/prod/* secret has a value. Until then, tasks start without them."
}

variable "domain_name" {
  type        = string
  default     = null
  description = "Null = no domain: CloudFront default name. Set = Cloudflare + ACM mode (ADR-021)."
}

variable "cloudflare_zone_id" {
  type        = string
  default     = null
  description = "Required with domain_name."
}

variable "monthly_budget_usd" {
  type    = number
  default = 650
}

variable "alert_emails" {
  type        = list(string)
  description = "Budget and alarm recipients. Set in prod.local.tfvars (gitignored)."
}

variable "turnstile_site_key" {
  type        = string
  description = "Cloudflare Turnstile public site key (not secret). Passed by the workflows from the TURNSTILE_SITE_KEY repo variable."
  validation {
    condition     = trimspace(var.turnstile_site_key) != ""
    error_message = "turnstile_site_key must be set (TF_VAR_turnstile_site_key from vars.TURNSTILE_SITE_KEY)."
  }
}
