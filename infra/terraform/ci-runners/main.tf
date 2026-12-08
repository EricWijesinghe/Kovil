# Dedicated, isolated VPC for ephemeral CI runners. Private subnets egress via NAT; no inbound.
module "vpc" {
  source  = "terraform-aws-modules/vpc/aws"
  version = "~> 6.0"

  name = "kovil-ci"
  cidr = var.vpc_cidr
  azs  = ["${var.region}a", "${var.region}c"]

  private_subnets = [cidrsubnet(var.vpc_cidr, 4, 0), cidrsubnet(var.vpc_cidr, 4, 1)]
  public_subnets  = [cidrsubnet(var.vpc_cidr, 4, 8), cidrsubnet(var.vpc_cidr, 4, 9)]

  enable_nat_gateway     = true
  single_nat_gateway     = false
  one_nat_gateway_per_az = true
  enable_dns_hostnames   = true
  enable_dns_support     = true

  # Flow logs: audit trail for runner egress.
  enable_flow_log                      = true
  create_flow_log_cloudwatch_log_group = true
  create_flow_log_cloudwatch_iam_role  = true
  flow_log_max_aggregation_interval    = 60
}

# Ephemeral autoscaling runners (github-aws-runners/github-runner). One job per instance, spot, auto-terminate.
module "runners" {
  source  = "github-aws-runners/github-runner/aws"
  version = "8.1.2"
  count   = var.enable_runners ? 1 : 0

  prefix     = "kovil-ci"
  aws_region = var.region
  vpc_id     = module.vpc.vpc_id
  subnet_ids = module.vpc.private_subnets

  github_app = {
    id             = var.github_app_id
    key_base64     = var.github_app_key_base64
    webhook_secret = var.github_app_webhook_secret
  }

  # Repo-level registration for this repo only (no org-wide runners).
  enable_organization_runners = false
  repository_white_list       = [var.github_repo]

  runner_extra_labels                   = ["kovil"]
  enable_ephemeral_runners              = true
  runner_os                             = "linux"
  instance_types                        = var.instance_types
  runners_maximum_count                 = var.runners_maximum_count
  create_service_linked_role_spot       = true
  enable_ssm_on_runners                 = false
  enable_user_data_debug_logging_runner = false

  # Docker is required by Testcontainers and image builds; the default AL2023 AMI does not ship it.
  userdata_pre_install = <<-EOT
    dnf install -y docker git
    systemctl enable --now docker
    usermod -aG docker ec2-user
  EOT

  block_device_mappings = [{
    device_name                = "/dev/xvda"
    delete_on_termination      = true
    volume_type                = "gp3"
    volume_size                = 80
    encrypted                  = true
    iops                       = null
    throughput                 = null
    kms_key_id                 = null
    snapshot_id                = null
    volume_initialization_rate = null
  }]

  instance_termination_watcher = { enable = true }
  enable_ami_housekeeper       = true
  ami_housekeeper_cleanup_config = {
    ssmParameterNames = ["*/ami-id"]
    minimumDaysOld    = 10
    amiFilters        = [{ Name = "name", Values = ["*al2023*"] }]
  }
}
