output "alb_dns_name" {
  value = aws_lb.this.dns_name
}

output "cluster_name" {
  value = aws_ecs_cluster.this.name
}

output "service_name" {
  value = aws_ecs_service.this.name
}

output "task_security_group_id" {
  value = aws_security_group.task.id
}

output "origin_secret_arn" {
  value = aws_secretsmanager_secret.origin.arn
}

output "origin_secret" {
  value     = random_password.origin.result
  sensitive = true
}
