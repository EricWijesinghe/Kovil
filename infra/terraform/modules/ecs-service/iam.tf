data "aws_iam_policy_document" "ecs_assume" {
  statement {
    actions = ["sts:AssumeRole"]
    principals {
      type        = "Service"
      identifiers = ["ecs-tasks.amazonaws.com"]
    }
  }
}

# Execution role: pull image, write logs, read only the secrets the task injects.
resource "aws_iam_role" "exec" {
  name                 = "kovil-${var.env}-${var.container_name}-exec"
  assume_role_policy   = data.aws_iam_policy_document.ecs_assume.json
  permissions_boundary = var.permissions_boundary_arn
}

resource "aws_iam_role_policy_attachment" "exec" {
  role       = aws_iam_role.exec.name
  policy_arn = "arn:aws:iam::aws:policy/service-role/AmazonECSTaskExecutionRolePolicy"
}

locals {
  exec_secret_arns = concat(values(var.secret_arns), var.cloudflare_tunnel ? [var.tunnel_token_secret_arn] : [])
}

# IAM matches the bare secret ARN. ECS valueFrom may add ":jsonKey::" suffixes, so keep the first 7 ARN fields.
resource "aws_iam_role_policy" "exec_secrets" {
  count = length(var.secret_arns) > 0 || var.cloudflare_tunnel ? 1 : 0
  role  = aws_iam_role.exec.id
  policy = jsonencode({
    Version = "2012-10-17"
    Statement = concat([{
      Effect   = "Allow"
      Action   = ["secretsmanager:GetSecretValue"]
      Resource = distinct([for a in local.exec_secret_arns : join(":", slice(split(":", a), 0, 7))])
      }], length(var.secret_kms_key_arns) == 0 ? [] : [{
      Effect   = "Allow"
      Action   = ["kms:Decrypt"]
      Resource = var.secret_kms_key_arns
    }])
  })
}

# Task role: AWS access only what the caller grants (S3 media, SQS). Toss, SOLAPI and juso use app credentials.
resource "aws_iam_role" "task" {
  name                 = "kovil-${var.env}-${var.container_name}-task"
  assume_role_policy   = data.aws_iam_policy_document.ecs_assume.json
  permissions_boundary = var.permissions_boundary_arn
}

resource "aws_iam_role_policy" "task" {
  count  = var.has_task_policy ? 1 : 0
  role   = aws_iam_role.task.id
  policy = var.task_policy_json
}
