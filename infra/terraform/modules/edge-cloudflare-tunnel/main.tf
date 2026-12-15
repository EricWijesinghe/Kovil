# Cloudflare Tunnel ingress (no ALB, no inbound ports). cloudflared sidecars in the ECS task dial out to Cloudflare;
# Cloudflare serves api_hostname and forwards over the tunnel to the app on localhost. Free on every Cloudflare plan.
# Replaces edge-cloudflare (ACM + ALB + X-Origin-Secret) for stacks that run without a load balancer.

resource "random_bytes" "tunnel_secret" {
  length = 32
}

resource "cloudflare_zero_trust_tunnel_cloudflared" "api" {
  account_id    = var.account_id
  name          = "kovil-${var.env}-api"
  config_src    = "cloudflare"
  tunnel_secret = random_bytes.tunnel_secret.base64
}

resource "cloudflare_zero_trust_tunnel_cloudflared_config" "api" {
  account_id = var.account_id
  tunnel_id  = cloudflare_zero_trust_tunnel_cloudflared.api.id
  config = {
    ingress = [
      {
        hostname = var.api_hostname
        service  = "http://localhost:${var.origin_port}"
        origin_request = {
          connect_timeout = 10
        }
      },
      # Anything else that reaches the tunnel is refused.
      { service = "http_status:404" },
    ]
  }
}

resource "cloudflare_dns_record" "api" {
  zone_id = var.zone_id
  name    = var.api_hostname
  type    = "CNAME"
  content = "${cloudflare_zero_trust_tunnel_cloudflared.api.id}.cfargotunnel.com"
  proxied = true
  ttl     = 1
}

data "cloudflare_zero_trust_tunnel_cloudflared_token" "api" {
  account_id = var.account_id
  tunnel_id  = cloudflare_zero_trust_tunnel_cloudflared.api.id
}

# The connector token is a credential: ECS injects it as TUNNEL_TOKEN from Secrets Manager, never as plain env.
resource "aws_secretsmanager_secret" "token" {
  name                    = "kovil/${var.env}/tunnel-token"
  description             = "Cloudflare Tunnel connector token for kovil-${var.env}-api"
  kms_key_id              = var.kms_key_arn
  recovery_window_in_days = 7
}

resource "aws_secretsmanager_secret_version" "token" {
  secret_id     = aws_secretsmanager_secret.token.id
  secret_string = data.cloudflare_zero_trust_tunnel_cloudflared_token.api.token
}
