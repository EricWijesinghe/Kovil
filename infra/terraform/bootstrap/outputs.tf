output "state_bucket" {
  value = module.state.bucket_id
}

output "plan_role_arn" {
  value = module.ci.plan_role_arn
}

output "apply_role_arn" {
  value = module.ci.apply_role_arn
}

output "deploy_role_arn" {
  value = module.ci.deploy_role_arn
}

output "build_role_arn" {
  value = module.ci.build_role_arn
}

output "ecr_repository_url" {
  value = aws_ecr_repository.api.repository_url
}
