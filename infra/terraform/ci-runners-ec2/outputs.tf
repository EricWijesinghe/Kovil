output "asg_name" {
  value = aws_autoscaling_group.runners.name
}

output "runner_security_group" {
  value = aws_security_group.runner.id
}

output "ci_mirror_images" {
  value = var.ci_mirror_images
}
