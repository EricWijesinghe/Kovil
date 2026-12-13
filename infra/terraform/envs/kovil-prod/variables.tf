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
  description = "Public API base domain in Cloudflare (api.<domain_name> -> ALB). Required: Cloudflare is the only ingress."
}

variable "cloudflare_zone_id" {
  type        = string
  description = "Cloudflare zone id for domain_name."
}

variable "api_image" {
  type        = string
  description = "kovil-api image by digest (build.yml pushes sha-tagged, immutable images). Set by the release workflow."
}

variable "api_cpu" {
  type    = number
  default = 512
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
}

variable "worker_cpu" {
  type    = number
  default = 256
}

variable "worker_memory" {
  type    = number
  default = 512
}

variable "worker_min_count" {
  type    = number
  default = 1
}

variable "worker_max_count" {
  type    = number
  default = 2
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
  default     = 120
  description = "Budget alarm threshold. The estimated always-on baseline is ~$90 (docs/runbooks/deploy-kovil-account.md)."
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
