output "vpc_id" {
  value = module.vpc.vpc_id
}

output "private_subnet_ids" {
  value = module.vpc.private_subnets
}

output "webhook_endpoint" {
  description = "Set as the GitHub App webhook URL (only when enable_runners = true)."
  value       = var.enable_runners ? module.runners[0].webhook.endpoint : null
}
