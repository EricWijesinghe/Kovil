output "api_public_url" {
  value = "https://api.${var.domain_name}"
}

output "cloudflare_tunnel_id" {
  value = module.edge_tunnel.tunnel_id
}

output "db_address" {
  value = module.db.address
}

output "media_bucket" {
  value = module.media.bucket_id
}

output "ecs_cluster" {
  value = module.api.cluster_name
}

output "ecs_api_service" {
  value = module.api.service_name
}

output "app_secret_name" {
  description = "Fill this JSON secret, then set app_secrets_ready = true"
  value       = aws_secretsmanager_secret.app.name
}
