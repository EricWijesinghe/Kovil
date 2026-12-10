variable "aws_account_id" {
  type        = string
  description = "Account for this environment. Passed by the workflow from AWS_ACCOUNT_ID; no default (T19-03)."
}

variable "region" {
  type    = string
  default = "ap-northeast-2"
}

variable "vpc_cidr" {
  type = string
}

variable "enable_nat" {
  type        = bool
  description = "false = no NAT gateway (staging cost). Tasks then run in public subnets with public IPs."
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

variable "api_cpu" {
  type = number
}

variable "api_memory" {
  type = number
}

variable "cloudflare_zone_id" {
  type = string
}

variable "api_hostname" {
  type = string
}

variable "web_hostnames" {
  type        = map(string)
  description = "Hostnames of the staging web apps (app, console, seller). Used for CORS and checkout redirects."
}

variable "monthly_budget_usd" {
  type = number
}

variable "alert_emails" {
  type = list(string)
}

variable "turnstile_site_key" {
  type        = string
  description = "Cloudflare Turnstile public site key (not secret). Passed by the workflows from the TURNSTILE_SITE_KEY repo variable."
  validation {
    condition     = trimspace(var.turnstile_site_key) != ""
    error_message = "turnstile_site_key must be set (TF_VAR_turnstile_site_key from vars.TURNSTILE_SITE_KEY)."
  }
}
