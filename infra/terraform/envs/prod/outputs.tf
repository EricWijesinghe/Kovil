output "api_public_url" {
  value = var.domain_name != null ? "https://api.${var.domain_name}" : "https://${one(module.edge_cdn[*].domain_name)}"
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

output "notify_events_queue_url" {
  value = module.notify_events.queue_url
}

output "cache_endpoint" {
  value = module.cache.primary_endpoint_address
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

output "app_secret_names" {
  description = "Secrets the owner fills before app_secrets_ready = true"
  value       = [for k in keys(local.app_secrets) : "kovil/prod/${k}"]
}

output "seller_events_queue_url" {
  value = module.seller_events.queue_url
}
