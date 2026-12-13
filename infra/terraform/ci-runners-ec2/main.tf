data "aws_vpc" "ci" {
  filter {
    name   = "tag:Name"
    values = [var.vpc_name]
  }
}

# Private subnets only: egress via the VPC NAT gateways, no public IPs, no inbound.
data "aws_subnets" "private" {
  filter {
    name   = "vpc-id"
    values = [data.aws_vpc.ci.id]
  }
  filter {
    name   = "tag:Name"
    values = ["kovil-ci-private-*"]
  }
}

data "aws_ami" "ubuntu" {
  most_recent = true
  owners      = ["099720109477"] # Canonical
  filter {
    name   = "name"
    values = ["ubuntu/images/hvm-ssd-gp3/ubuntu-noble-24.04-amd64-server-*"]
  }
  filter {
    name   = "state"
    values = ["available"]
  }
}

# Auto Scaling's service-linked role must use the key to launch encrypted EBS volumes.
data "aws_iam_policy_document" "ebs_key" {
  statement {
    sid       = "AccountAdmin"
    actions   = ["kms:*"]
    resources = ["*"]
    principals {
      type        = "AWS"
      identifiers = ["arn:aws:iam::${var.aws_account_id}:root"]
    }
  }
  statement {
    sid = "AutoScalingServiceLinkedRole"
    actions = [
      "kms:Encrypt", "kms:Decrypt", "kms:ReEncrypt*", "kms:GenerateDataKey*", "kms:DescribeKey",
    ]
    resources = ["*"]
    principals {
      type        = "AWS"
      identifiers = ["arn:aws:iam::${var.aws_account_id}:role/aws-service-role/autoscaling.amazonaws.com/AWSServiceRoleForAutoScaling"]
    }
  }
  statement {
    sid       = "AutoScalingCreateGrant"
    actions   = ["kms:CreateGrant"]
    resources = ["*"]
    principals {
      type        = "AWS"
      identifiers = ["arn:aws:iam::${var.aws_account_id}:role/aws-service-role/autoscaling.amazonaws.com/AWSServiceRoleForAutoScaling"]
    }
    condition {
      test     = "Bool"
      variable = "kms:GrantIsForAWSResource"
      values   = ["true"]
    }
  }
}

resource "aws_kms_key" "ebs" {
  description             = "KOVIL CI runner EBS volumes"
  enable_key_rotation     = true
  deletion_window_in_days = 14
  policy                  = data.aws_iam_policy_document.ebs_key.json
}

resource "aws_kms_alias" "ebs" {
  name          = "alias/kovil-ci-runner-ebs"
  target_key_id = aws_kms_key.ebs.key_id
}

resource "aws_secretsmanager_secret" "runner_config" {
  name                    = "kovil/ci-runner/config"
  recovery_window_in_days = 7
}

resource "aws_security_group" "runner" {
  name        = "kovil-ci-runner"
  description = "KOVIL CI runners: no inbound, egress only"
  vpc_id      = data.aws_vpc.ci.id

  egress {
    description = "outbound (GitHub, package registries, AWS APIs)"
    from_port   = 0
    to_port     = 0
    protocol    = "-1"
    cidr_blocks = ["0.0.0.0/0"]
  }
}

data "aws_iam_policy_document" "assume_ec2" {
  statement {
    actions = ["sts:AssumeRole"]
    principals {
      type        = "Service"
      identifiers = ["ec2.amazonaws.com"]
    }
  }
}

resource "aws_iam_role" "runner" {
  name                 = "kovil-ci-runner"
  assume_role_policy   = data.aws_iam_policy_document.assume_ec2.json
  permissions_boundary = var.permissions_boundary_arn
}

resource "aws_iam_role_policy_attachment" "ssm" {
  role       = aws_iam_role.runner.name
  policy_arn = "arn:aws:iam::aws:policy/AmazonSSMManagedInstanceCore"
}

data "aws_iam_policy_document" "one_secret" {
  statement {
    actions   = ["secretsmanager:GetSecretValue"]
    resources = [aws_secretsmanager_secret.runner_config.arn]
  }
}

resource "aws_iam_role_policy" "one_secret" {
  name   = "read-runner-config-secret"
  role   = aws_iam_role.runner.id
  policy = data.aws_iam_policy_document.one_secret.json
}

# Pull-only mirror of the Docker Hub images CI uses; the runner role gets read access to these repos and nothing else.
locals {
  ecr_registry     = "${var.aws_account_id}.dkr.ecr.${var.region}.amazonaws.com"
  ci_mirror_prefix = "${local.ecr_registry}/kovil-ci-mirror/"
}

resource "aws_ecr_repository" "ci_mirror" {
  for_each             = toset([for ref in var.ci_mirror_images : split(":", ref)[0]])
  name                 = "kovil-ci-mirror/${each.value}"
  image_tag_mutability = "MUTABLE"

  image_scanning_configuration {
    scan_on_push = true
  }
}

data "aws_iam_policy_document" "ci_mirror_pull" {
  statement {
    sid       = "AuthToken"
    actions   = ["ecr:GetAuthorizationToken"]
    resources = ["*"]
  }
  statement {
    sid       = "PullMirror"
    actions   = ["ecr:BatchGetImage", "ecr:GetDownloadUrlForLayer", "ecr:BatchCheckLayerAvailability"]
    resources = [for repo in aws_ecr_repository.ci_mirror : repo.arn]
  }
}

resource "aws_iam_role_policy" "ci_mirror_pull" {
  name   = "pull-ci-mirror"
  role   = aws_iam_role.runner.id
  policy = data.aws_iam_policy_document.ci_mirror_pull.json
}

resource "aws_iam_instance_profile" "runner" {
  name = "kovil-ci-runner"
  role = aws_iam_role.runner.name
}

resource "aws_launch_template" "runner" {
  name_prefix            = "kovil-ci-runner-"
  image_id               = data.aws_ami.ubuntu.id
  update_default_version = true

  iam_instance_profile {
    arn = aws_iam_instance_profile.runner.arn
  }

  vpc_security_group_ids = [aws_security_group.runner.id]

  metadata_options {
    http_endpoint               = "enabled"
    http_tokens                 = "required" # IMDSv2 only
    http_put_response_hop_limit = 1          # containers cannot reach IMDS
  }

  block_device_mappings {
    device_name = "/dev/sda1"
    ebs {
      volume_size           = 100
      volume_type           = "gp3"
      encrypted             = true
      kms_key_id            = aws_kms_key.ebs.arn
      delete_on_termination = true
    }
  }

  user_data = base64encode(templatefile("${path.module}/bootstrap.sh.tftpl", {
    runner_version   = var.runner_version
    runner_sha256    = var.runner_sha256
    ecr_registry     = local.ecr_registry
    ci_mirror_prefix = local.ci_mirror_prefix
    ci_mirror_refs   = join(" ", var.ci_mirror_images)
  }))

  tag_specifications {
    resource_type = "instance"
    tags          = { Name = "kovil-ci-runner" }
  }
  tag_specifications {
    resource_type = "volume"
    tags          = { Name = "kovil-ci-runner" }
  }
}

resource "aws_autoscaling_group" "runners" {
  name                      = "kovil-ci-runners"
  min_size                  = 0
  max_size                  = var.runner_count
  desired_capacity          = var.runner_count
  vpc_zone_identifier       = data.aws_subnets.private.ids
  health_check_type         = "EC2"
  wait_for_capacity_timeout = "0"

  mixed_instances_policy {
    launch_template {
      launch_template_specification {
        launch_template_id = aws_launch_template.runner.id
        version            = aws_launch_template.runner.latest_version
      }
      dynamic "override" {
        for_each = var.instance_types
        content {
          instance_type = override.value
        }
      }
    }
    instances_distribution {
      on_demand_base_capacity                  = var.on_demand_base_capacity
      on_demand_percentage_above_base_capacity = 0
      spot_allocation_strategy                 = "price-capacity-optimized"
    }
  }

  tag {
    key                 = "Name"
    value               = "kovil-ci-runner"
    propagate_at_launch = true
  }
  tag {
    key                 = "Project"
    value               = "KOVIL"
    propagate_at_launch = true
  }

  lifecycle {
    create_before_destroy = true
  }
}
