output "api_public_url" {
  value = "https://api.${var.domain_name}"
}

output "api_alb_dns_name" {
  value = module.api.alb_dns_name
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

output "ecs_worker_service" {
  value = module.worker.service_name
}

output "app_secret_name" {
  description = "Fill this JSON secret, then set app_secrets_ready = true"
  value       = aws_secretsmanager_secret.app.name
}
