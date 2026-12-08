output "log_group_name" {
  value = aws_cloudwatch_log_group.api.name
}

output "alb_dns_name" {
  value = one(aws_lb.this[*].dns_name)
}

output "alb_arn" {
  value = one(aws_lb.this[*].arn)
}

output "alb_arn_suffix" {
  value = one(aws_lb.this[*].arn_suffix)
}

output "target_group_arn_suffix" {
  value = one(aws_lb_target_group.api[*].arn_suffix)
}

output "cluster_name" {
  value = local.cluster_name
}

output "service_name" {
  value = aws_ecs_service.this.name
}

output "task_security_group_id" {
  value = aws_security_group.task.id
}

output "origin_secret_arn" {
  value = one(aws_secretsmanager_secret.origin[*].arn)
}

output "origin_secret" {
  value     = one(random_password.origin[*].result)
  sensitive = true
}

output "exec_role_arn" {
  value = aws_iam_role.exec.arn
}

output "task_role_arn" {
  value = aws_iam_role.task.arn
}
