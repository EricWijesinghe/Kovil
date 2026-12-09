resource "cloudflare_dns_record" "api" {
  zone_id = var.zone_id
  name    = var.api_hostname
  type    = "CNAME"
  content = var.alb_dns_name
  proxied = true
  ttl     = 1
}

# Adds the origin lock header on every API request before it reaches the ALB (ADR-021).
resource "cloudflare_ruleset" "origin_header" {
  zone_id     = var.zone_id
  name        = "kovil-${var.env}-origin-secret"
  kind        = "zone"
  phase       = "http_request_late_transform"
  description = "Attach X-Origin-Secret for the API origin"
  rules = concat([{
    action      = "rewrite"
    expression  = "(http.host eq \"${var.api_hostname}\")"
    description = "API origin lock"
    enabled     = true
    action_parameters = {
      headers = {
        "X-Origin-Secret" = {
          operation = "set"
          value     = var.origin_secret
        }
      }
    }
    }], [for host, secret in var.extra_origin_hosts : {
    action      = "rewrite"
    expression  = "(http.host eq \"${host}\")"
    description = "API origin lock (${host})"
    enabled     = true
    action_parameters = {
      headers = {
        "X-Origin-Secret" = {
          operation = "set"
          value     = secret
        }
      }
    }
  }])
}
