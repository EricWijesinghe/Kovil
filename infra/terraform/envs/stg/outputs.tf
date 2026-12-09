output "api_alb_dns_name" {
  value = module.api.alb_dns_name
}

output "api_public_url" {
  value = "https://${var.api_hostname}"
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

output "seller_events_queue_url" {
  value = module.seller_events.queue_url
}

output "ecs_cluster" {
  value = module.api.cluster_name
}

output "ecs_api_service" {
  value = module.api.service_name
}

# Read by prod's edge (remote state) to add this host to the shared origin-lock ruleset.
output "origin_secret" {
  value     = module.api.origin_secret
  sensitive = true
}
