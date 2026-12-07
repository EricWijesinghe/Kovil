variable "env" {
  type = string
}

variable "zone_id" {
  type        = string
  description = "Cloudflare zone ID of the public domain."
}

variable "api_hostname" {
  type        = string
  description = "Public API host, e.g. api.example.kr."
}

variable "alb_dns_name" {
  type        = string
  description = "ALB DNS name the proxied record points to."
}

variable "origin_secret" {
  type        = string
  sensitive   = true
  description = "Value Cloudflare adds as X-Origin-Secret; must match the ALB rule (ecs-service)."
}
