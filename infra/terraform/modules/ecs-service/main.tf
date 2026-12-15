locals {
  name         = "kovil-${var.env}-${var.container_name}"
  cluster_name = coalesce(var.existing_cluster_name, one(aws_ecs_cluster.this[*].name))
  task_subnets = var.assign_public_ip ? var.public_subnet_ids : var.private_subnet_ids
  logs_kms_arn = var.kms_key_arn != null ? var.kms_key_arn : one(aws_kms_key.logs[*].arn)
  tunnel       = var.cloudflare_tunnel
  log_options = {
    awslogs-group  = aws_cloudwatch_log_group.api.name
    awslogs-region = var.region
  }
  readiness_url  = "http://127.0.0.1:${var.container_port}${var.health_check_path}"
  tools          = "/edge-tools/busybox"
  app_memory     = var.memory - var.sidecar_memory["cloudflared"] - var.sidecar_memory["tools"]
  min_app_memory = 512

  app_container = {
    name      = var.container_name
    image     = var.image
    essential = true
    # Sidecars have hard limits; the app (JVM sizes heap from this) gets the remainder of the task memory.
    memory = local.tunnel ? local.app_memory : null
    # Stops after cloudflared (dependsOn reverses on shutdown); Spring graceful shutdown gets its 30 s.
    stopTimeout = local.tunnel ? 45 : null
    # shortcut: root filesystem writable so Tomcat can use the image /tmp (task volumes are root-owned, app runs as 65532). Upgrade: readonlyRootFilesystem plus a volume owned by 65532, or an EFS access point.
    readonlyRootFilesystem = false
    portMappings           = [{ containerPort = var.container_port, protocol = "tcp" }]
    environment            = [for k, v in var.environment : { name = k, value = v }]
    secrets                = [for k, v in var.secret_arns : { name = k, valueFrom = v }]
    logConfiguration       = { logDriver = "awslogs", options = merge(local.log_options, { awslogs-stream-prefix = var.container_name }) }
  }

  # Init: copies the static busybox binary into a task-local volume, then exits. cloudflared's image is distroless
  # (no shell), so it borrows this busybox for its readiness wait and its health check.
  tools_container = {
    name                   = "edge-tools"
    image                  = var.tools_image
    essential              = false
    memory                 = var.sidecar_memory["tools"]
    readonlyRootFilesystem = true
    command                = ["cp", "/bin/busybox", local.tools]
    mountPoints            = [{ sourceVolume = "edge-tools", containerPath = "/edge-tools", readOnly = false }]
    logConfiguration       = { logDriver = "awslogs", options = merge(local.log_options, { awslogs-stream-prefix = "edge-tools" }) }
  }

  # Tunnel connector. Waits (no ECS dependency timeout involved) until the app answers readiness, then execs
  # cloudflared, so a starting task never receives traffic. Its health check probes the app: after the start period
  # a hung app fails it, ECS replaces the task, and a bad image trips the deployment circuit breaker.
  # dependsOn app START: on shutdown cloudflared stops first and drains, then the app stops.
  cloudflared_container = {
    name                   = "cloudflared"
    image                  = var.cloudflared_image
    essential              = true
    memory                 = var.sidecar_memory["cloudflared"]
    readonlyRootFilesystem = true
    stopTimeout            = 30
    entryPoint             = [local.tools, "sh", "-c"]
    command = [join(" ", [
      "until ${local.tools} wget -q -T 3 -O /dev/null ${local.readiness_url}; do ${local.tools} sleep 3; done;",
      "exec cloudflared tunnel --no-autoupdate --grace-period 20s run",
    ])]
    mountPoints = [{ sourceVolume = "edge-tools", containerPath = "/edge-tools", readOnly = true }]
    secrets     = local.tunnel ? [{ name = "TUNNEL_TOKEN", valueFrom = var.tunnel_token_secret_arn }] : []
    dependsOn = [
      { containerName = "edge-tools", condition = "SUCCESS" },
      { containerName = var.container_name, condition = "START" },
    ]
    healthCheck = {
      command     = ["CMD", local.tools, "wget", "-q", "-T", "3", "-O", "/dev/null", local.readiness_url]
      interval    = 15
      timeout     = 5
      retries     = 3
      startPeriod = var.health_check_grace_period_seconds
    }
    logConfiguration = { logDriver = "awslogs", options = merge(local.log_options, { awslogs-stream-prefix = "cloudflared" }) }
  }

  # null-valued keys are dropped so the JSON matches what ECS stores (no perpetual diff).
  containers = [for c in [local.app_container, local.tools_container, local.cloudflared_container] :
  { for k, v in c : k => v if v != null } if local.tunnel || c.name == var.container_name]
}

resource "aws_kms_key" "logs" {
  count                   = var.kms_key_arn == null ? 1 : 0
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
  kms_key_id        = local.logs_kms_arn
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
  container_definitions = jsonencode(local.containers)

  dynamic "volume" {
    for_each = local.tunnel ? ["edge-tools"] : []
    content {
      name = volume.value
    }
  }

  lifecycle {
    precondition {
      condition     = !local.tunnel || (var.tunnel_token_secret_arn != null && local.app_memory >= local.min_app_memory)
      error_message = "cloudflare_tunnel needs tunnel_token_secret_arn and leaves the app at least 512 MiB after the sidecar limits."
    }
  }
}

resource "aws_security_group" "task" {
  name        = "${local.name}-task"
  description = "ECS tasks: ingress from ALB only (none with a tunnel); egress to HTTPS and data stores"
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
  description       = "Toss, SOLAPI, juso, Turnstile, Expo, ECR, Secrets Manager, Cloudflare API, S3 (via gateway endpoint)"
  cidr_ipv4         = "0.0.0.0/0"
  from_port         = 443
  to_port           = 443
  ip_protocol       = "tcp"
}

# cloudflared dials the Cloudflare edge on 7844 (QUIC over UDP, falls back to HTTP/2 over TCP).
resource "aws_vpc_security_group_egress_rule" "task_tunnel" {
  for_each          = local.tunnel ? toset(["tcp", "udp"]) : toset([])
  security_group_id = aws_security_group.task.id
  description       = "Cloudflare Tunnel edge (${each.value})"
  cidr_ipv4         = "0.0.0.0/0"
  from_port         = 7844
  to_port           = 7844
  ip_protocol       = each.value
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
  health_check_grace_period_seconds  = var.load_balanced ? var.health_check_grace_period_seconds : null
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

# Keeps state of stacks created before the key became optional.
moved {
  from = aws_kms_key.logs
  to   = aws_kms_key.logs[0]
}
