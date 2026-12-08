# Origin lock (ADR-021): the ALB forwards only requests carrying the shared X-Origin-Secret header.
# CloudFront (no-domain) or Cloudflare (domain) adds it at the edge. The value lives in Secrets Manager.
locals {
  listener_port     = var.certificate_arn == null ? 80 : 443
  listener_protocol = var.certificate_arn == null ? "HTTP" : "HTTPS"
}

resource "random_password" "origin" {
  count   = var.load_balanced ? 1 : 0
  length  = 48
  special = false
}

resource "aws_secretsmanager_secret" "origin" {
  count                   = var.load_balanced ? 1 : 0
  name                    = "kovil/${var.env}/origin-secret"
  recovery_window_in_days = 7
}

resource "aws_secretsmanager_secret_version" "origin" {
  count         = var.load_balanced ? 1 : 0
  secret_id     = aws_secretsmanager_secret.origin[0].id
  secret_string = random_password.origin[0].result
}

resource "aws_security_group" "alb" {
  count       = var.load_balanced ? 1 : 0
  name        = "kovil-${var.env}-${var.container_name}-alb"
  description = "ALB ingress: Cloudflare ranges (domain mode) or the VPC (CloudFront VPC origin)"
  vpc_id      = var.vpc_id
}

resource "aws_vpc_security_group_ingress_rule" "alb_cidr" {
  for_each          = toset(var.ingress_cidr_blocks)
  security_group_id = aws_security_group.alb[0].id
  description       = "Cloudflare edge"
  cidr_ipv4         = each.value
  from_port         = local.listener_port
  to_port           = local.listener_port
  ip_protocol       = "tcp"
}

resource "aws_vpc_security_group_egress_rule" "alb_to_tasks" {
  count                        = var.load_balanced ? 1 : 0
  security_group_id            = aws_security_group.alb[0].id
  referenced_security_group_id = aws_security_group.task.id
  from_port                    = var.container_port
  to_port                      = var.container_port
  ip_protocol                  = "tcp"
}

resource "aws_lb" "this" {
  count                      = var.load_balanced ? 1 : 0
  name                       = "kovil-${var.env}-${var.container_name}"
  load_balancer_type         = "application"
  internal                   = var.alb_internal
  subnets                    = coalesce(var.alb_subnet_ids, var.public_subnet_ids)
  security_groups            = [aws_security_group.alb[0].id]
  drop_invalid_header_fields = true
  enable_deletion_protection = var.deletion_protection
}

resource "aws_lb_target_group" "api" {
  count       = var.load_balanced ? 1 : 0
  name        = "kovil-${var.env}-${var.container_name}"
  port        = var.container_port
  protocol    = "HTTP"
  target_type = "ip"
  vpc_id      = var.vpc_id
  health_check {
    path                = var.health_check_path
    matcher             = "200"
    interval            = 15
    healthy_threshold   = 2
    unhealthy_threshold = 3
  }
}

resource "aws_lb_listener" "this" {
  count             = var.load_balanced ? 1 : 0
  load_balancer_arn = aws_lb.this[0].arn
  port              = local.listener_port
  protocol          = local.listener_protocol
  ssl_policy        = var.certificate_arn == null ? null : "ELBSecurityPolicy-TLS13-1-2-2021-06"
  certificate_arn   = var.certificate_arn
  default_action {
    type = "fixed-response"
    fixed_response {
      content_type = "text/plain"
      message_body = "forbidden"
      status_code  = "403"
    }
  }
}

resource "aws_lb_listener_rule" "origin_secret" {
  count        = var.load_balanced ? 1 : 0
  listener_arn = aws_lb_listener.this[0].arn
  priority     = 10
  action {
    type             = "forward"
    target_group_arn = aws_lb_target_group.api[0].arn
  }
  condition {
    http_header {
      http_header_name = "X-Origin-Secret"
      values           = [random_password.origin[0].result]
    }
  }
}
