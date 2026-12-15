variable "aws_account_id" {
  type        = string
  description = "KOVIL company account (088146583376). Passed by the workflow from vars.AWS_ACCOUNT_ID. No default."
}

variable "region" {
  type    = string
  default = "ap-northeast-2"
}

variable "vpc_cidr" {
  type    = string
  default = "10.30.0.0/16"
  # Distinct from the DODA-era envs/prod (10.20.0.0/16) so the two stacks never overlap if both are ever routed.
}

variable "domain_name" {
  type        = string
  description = "Public API base domain in Cloudflare (api.<domain_name> -> Cloudflare Tunnel). Required: the tunnel is the only ingress."
}

variable "cloudflare_account_id" {
  type        = string
  description = "Cloudflare account id (KOVIL's Cloudflare account) that owns the zone; tunnels are account-level."
}

variable "cloudflare_zone_id" {
  type        = string
  description = "Cloudflare zone id for domain_name."
}

variable "api_image" {
  type        = string
  description = "kovil-api image by digest (build.yml pushes sha-tagged, immutable images). Set by the release workflow."
}

# Account policy: Fargate 0.25-0.5 vCPU, at most 2 tasks.
variable "api_cpu" {
  type    = number
  default = 512
  validation {
    condition     = contains([256, 512], var.api_cpu)
    error_message = "api_cpu must be 256 or 512 (KOVIL account limit: 0.25-0.5 vCPU)."
  }
}

variable "api_memory" {
  type    = number
  default = 1024
}

variable "api_min_count" {
  type    = number
  default = 1
}

variable "api_max_count" {
  type    = number
  default = 2
  validation {
    condition     = var.api_max_count >= 1 && var.api_max_count <= 2
    error_message = "api_max_count must be 1 or 2 (KOVIL account limit: at most 2 tasks)."
  }
}

variable "db_instance_class" {
  type    = string
  default = "db.t4g.micro"
}

variable "db_storage_gb" {
  type    = number
  default = 20
}

variable "db_max_storage_gb" {
  type    = number
  default = 50
}

variable "backup_retention_days" {
  type    = number
  default = 7
}

variable "deletion_protection" {
  type    = bool
  default = true
}

variable "juso_base_url" {
  type    = string
  default = "https://business.juso.go.kr/addrlink/addrLinkApi.do"
}

variable "turnstile_site_key" {
  type        = string
  default     = ""
  description = "Cloudflare Turnstile public site key (not secret). Passed from the TURNSTILE_SITE_KEY repo variable."
}

variable "monthly_budget_usd" {
  type        = number
  default     = 45
  description = "Stack budget (USD, excl. VAT, Project=KOVIL-tagged cost only). Tagged baseline ~$40.55/month (runbook cost table minus untagged public IPv4); alerts on actual or forecast > 100%."
}

variable "alert_emails" {
  type        = list(string)
  description = "Budget and alarm recipients (company mailbox). Set in kovil-prod.tfvars."
}

variable "app_secrets_ready" {
  type        = bool
  default     = false
  description = "Set true after the owner fills the kovil/prod/app secret JSON. Until then tasks do not start."
}

# Cost guardrail (kovil-cost-guardrail) is created and protected outside terraform by the account owner. Every IAM role
# terraform creates uses it as its permissions boundary. A boundary only grants what it Allows, so a deny-only policy
# would leave every role with no permissions: refuse to plan until it carries an Allow statement.
variable "permissions_boundary_arn" {
  type        = string
  default     = "arn:aws:iam::088146583376:policy/kovil-cost-guardrail"
  description = "Permissions boundary for every IAM role terraform creates (KOVIL cost guardrail; not managed here)."
  validation {
    condition     = can(regex("^arn:aws:iam::[0-9]{12}:policy/.+$", var.permissions_boundary_arn))
    error_message = "permissions_boundary_arn must be an IAM policy ARN."
  }
}
