locals {
  name         = "kovil-${var.env}-${var.container_name}"
  cluster_name = coalesce(var.existing_cluster_name, one(aws_ecs_cluster.this[*].name))
  task_subnets = var.assign_public_ip ? var.public_subnet_ids : var.private_subnet_ids
}

resource "aws_kms_key" "logs" {
  description             = "kovil-${var.env}-ecs-logs"
  enable_key_rotation     = true
  deletion_window_in_days = 30
  policy                  = data.aws_iam_policy_document.logs_kms.json
}

data "aws_caller_identity" "current" {}

data "aws_iam_policy_document" "logs_kms" {
  statement {
    sid       = "RootAccount"
    actions   = ["kms:*"]
    resources = ["*"]
    principals {
      type        = "AWS"
      identifiers = ["arn:aws:iam::${data.aws_caller_identity.current.account_id}:root"]
    }
  }
  statement {
    sid       = "CloudWatchLogs"
    actions   = ["kms:Encrypt*", "kms:Decrypt*", "kms:ReEncrypt*", "kms:GenerateDataKey*", "kms:Describe*"]
    resources = ["*"]
    principals {
      type        = "Service"
      identifiers = ["logs.${var.region}.amazonaws.com"]
    }
  }
}

resource "aws_cloudwatch_log_group" "api" {
  name              = "/kovil/${var.env}/${var.container_name}"
  retention_in_days = 30
  kms_key_id        = aws_kms_key.logs.arn
}

resource "aws_ecs_cluster" "this" {
  count = var.create_cluster ? 1 : 0
  name  = "kovil-${var.env}"
}

resource "aws_ecs_task_definition" "this" {
  family                   = local.name
  requires_compatibilities = ["FARGATE"]
  network_mode             = "awsvpc"
  cpu                      = var.cpu
  memory                   = var.memory
  execution_role_arn       = aws_iam_role.exec.arn
  task_role_arn            = aws_iam_role.task.arn
  runtime_platform {
    cpu_architecture        = "ARM64"
    operating_system_family = "LINUX"
  }
  # Read-only root filesystem: Tomcat and the JVM need a writable tmp dir, so /tmp is a task-local volume.
  volume {
    name = "tmp"
  }

  container_definitions = jsonencode([{
    name                   = var.container_name
    image                  = var.image
    essential              = true
    readonlyRootFilesystem = true
    mountPoints            = [{ sourceVolume = "tmp", containerPath = "/tmp", readOnly = false }]
    portMappings           = [{ containerPort = var.container_port, protocol = "tcp" }]
    environment            = [for k, v in var.environment : { name = k, value = v }]
    secrets                = [for k, v in var.secret_arns : { name = k, valueFrom = v }]
    logConfiguration = {
      logDriver = "awslogs"
      options = {
        awslogs-group         = aws_cloudwatch_log_group.api.name
        awslogs-region        = var.region
        awslogs-stream-prefix = var.container_name
      }
    }
  }])
}

resource "aws_security_group" "task" {
  name        = "${local.name}-task"
  description = "ECS tasks: ingress from ALB only; egress to HTTPS and data stores"
  vpc_id      = var.vpc_id
}

resource "aws_vpc_security_group_ingress_rule" "task_from_alb" {
  count                        = var.load_balanced ? 1 : 0
  security_group_id            = aws_security_group.task.id
  referenced_security_group_id = aws_security_group.alb[0].id
  from_port                    = var.container_port
  to_port                      = var.container_port
  ip_protocol                  = "tcp"
}

resource "aws_vpc_security_group_egress_rule" "task_https" {
  security_group_id = aws_security_group.task.id
  description       = "Toss, SOLAPI, juso, Turnstile, Expo, ECR, Secrets Manager, S3 (via gateway endpoint)"
  cidr_ipv4         = "0.0.0.0/0"
  from_port         = 443
  to_port           = 443
  ip_protocol       = "tcp"
}

resource "aws_vpc_security_group_egress_rule" "task_postgres" {
  security_group_id            = aws_security_group.task.id
  description                  = "PostgreSQL"
  referenced_security_group_id = var.database_security_group_id
  from_port                    = 5432
  to_port                      = 5432
  ip_protocol                  = "tcp"
}

resource "aws_vpc_security_group_egress_rule" "task_valkey" {
  count                        = var.cache_enabled ? 1 : 0
  security_group_id            = aws_security_group.task.id
  description                  = "Valkey"
  referenced_security_group_id = var.cache_security_group_id
  from_port                    = 6379
  to_port                      = 6379
  ip_protocol                  = "tcp"
}

resource "aws_vpc_security_group_ingress_rule" "database_from_task" {
  security_group_id            = var.database_security_group_id
  description                  = "PostgreSQL from ${local.name} tasks"
  referenced_security_group_id = aws_security_group.task.id
  from_port                    = 5432
  to_port                      = 5432
  ip_protocol                  = "tcp"
}

resource "aws_vpc_security_group_ingress_rule" "cache_from_task" {
  count                        = var.cache_enabled ? 1 : 0
  security_group_id            = var.cache_security_group_id
  description                  = "Valkey from ${local.name} tasks"
  referenced_security_group_id = aws_security_group.task.id
  from_port                    = 6379
  to_port                      = 6379
  ip_protocol                  = "tcp"
}

resource "aws_ecs_service" "this" {
  name                               = local.name
  cluster                            = local.cluster_name
  task_definition                    = aws_ecs_task_definition.this.arn
  desired_count                      = var.desired_count
  launch_type                        = "FARGATE"
  enable_execute_command             = false
  health_check_grace_period_seconds  = var.load_balanced ? 60 : null
  deployment_minimum_healthy_percent = 100
  deployment_maximum_percent         = 200
  deployment_circuit_breaker {
    enable   = true
    rollback = true
  }
  network_configuration {
    subnets          = local.task_subnets
    security_groups  = [aws_security_group.task.id]
    assign_public_ip = var.assign_public_ip
  }
  dynamic "load_balancer" {
    for_each = var.load_balanced ? [1] : []
    content {
      target_group_arn = aws_lb_target_group.api[0].arn
      container_name   = var.container_name
      container_port   = var.container_port
    }
  }
  depends_on = [aws_lb_listener.this]

  # Image deploys run through .github/actions/ecs-deploy (digest-pinned, circuit breaker). Terraform must not revert them.
  lifecycle {
    # Autoscaling owns the count (API only); deploys own the image.
    # alarms: the deploy action sets the ALB rollback alarms; Terraform must not send an empty block.
    ignore_changes = [task_definition, desired_count, alarms]
  }
}
