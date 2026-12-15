output "api_hostname" {
  value = cloudflare_dns_record.api.name
}

output "tunnel_id" {
  value = cloudflare_zero_trust_tunnel_cloudflared.api.id
}

output "token_secret_arn" {
  value = aws_secretsmanager_secret_version.token.secret_arn
}
