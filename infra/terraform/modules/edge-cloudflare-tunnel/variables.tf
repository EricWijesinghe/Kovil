variable "env" {
  type = string
}

variable "account_id" {
  type        = string
  description = "Cloudflare account id that owns the zone (tunnels are account-level)."
}

variable "zone_id" {
  type        = string
  description = "Cloudflare zone id of the public domain."
}

variable "api_hostname" {
  type        = string
  description = "Public API host, e.g. api.example.kr."
}

variable "origin_port" {
  type        = number
  default     = 8080
  description = "App port inside the task (cloudflared shares the task network namespace)."
}

variable "kms_key_arn" {
  type        = string
  default     = null
  description = "CMK for the token secret. Null = aws/secretsmanager."
}
