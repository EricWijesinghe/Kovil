output "api_alb_dns_name" {
  value = module.api.alb_dns_name
}

output "db_endpoint" {
  value = module.db.endpoint
}

output "media_bucket" {
  value = module.media.bucket_id
}

output "events_queue_url" {
  value = module.events.queue_url
}

output "notify_events_queue_url" {
  value = module.notify_events.queue_url
}

output "seller_events_queue_url" {
  value = module.seller_events.queue_url
}
