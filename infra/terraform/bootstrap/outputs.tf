output "state_bucket" {
  value = module.state.bucket_id
}

output "plan_role_arn" {
  value = module.ci.plan_role_arn
}

output "apply_role_arn" {
  value = module.ci.apply_role_arn
}
