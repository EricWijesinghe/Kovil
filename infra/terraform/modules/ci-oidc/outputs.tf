output "plan_role_arn" {
  value = aws_iam_role.plan.arn
}

output "apply_role_arn" {
  value = aws_iam_role.apply.arn
}

output "deploy_role_arn" {
  value = aws_iam_role.deploy.arn
}

output "build_role_arn" {
  value = aws_iam_role.build.arn
}

output "oidc_provider_arn" {
  value = data.aws_iam_openid_connect_provider.github.arn
}
