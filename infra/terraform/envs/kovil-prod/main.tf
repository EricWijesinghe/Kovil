# Lightest auto-scaling stack for KOVIL's own account. Shape (see docs/runbooks/deploy-kovil-account.md):
#   - ECS Fargate, ARM64, no NAT: tasks in public subnets with public IPv4, ingress locked to the ALB / nothing.
#   - api: 0.5 vCPU / 1 GB, behind one ALB, CPU target tracking, min 1 / max 2.
#   - worker (outbox relay, jobs): 0.25 vCPU / 0.5 GB, no ALB, scales on notify queue depth, min 1 / max 2.
#   - RDS PostgreSQL db.t4g.micro, single-AZ, private subnets, no read replica, no ElastiCache (Valkey flag off).
#   - Cloudflare proxies api.<domain> -> ALB (origin-secret header + Cloudflare-only ingress).
# Config contract is identical to envs/prod (same env var and secret names as backend application-prod.yml).

locals {
  app_environment = {
    SPRING_PROFILES_ACTIVE     = "prod"
    DATABASE_URL               = "jdbc:postgresql://${module.db.address}:${module.db.port}/kovil?sslmode=verify-full&sslrootcert=/etc/ssl/certs/rds-global-bundle.pem"
    DATABASE_USER              = "kovil"
    KOVIL_EVENTS_SQS_ENABLED   = "true"
    NOTIFY_EVENTS_QUEUE_URL    = module.notify_events.queue_url
    SELLER_EVENTS_QUEUE_URL    = module.seller_events.queue_url
    JUSO_BASE_URL              = var.juso_base_url
    KOVIL_SCALE_VALKEY_ENABLED = "false"
    KOVIL_TURNSTILE_SITE_KEY   = var.turnstile_site_key
  }
  db_secret_arns = {
    DATABASE_PASSWORD = "${module.db.master_user_secret_arn}:password::"
  }
}

module "network" {
  source             = "../../modules/network"
  env                = "prod"
  vpc_cidr           = var.vpc_cidr
  enable_nat         = false
  single_nat_gateway = true
}

module "media" {
  source = "../../modules/s3-bucket"
  env    = "prod"
  name   = "media"
}

module "notify_events" {
  source            = "../../modules/sqs-queue"
  env               = "prod"
  name              = "notify-events"
  max_receive_count = 6
}

module "seller_events" {
  source = "../../modules/sqs-queue"
  env    = "prod"
  name   = "seller-events"
}

module "db" {
  source                   = "../../modules/rds-postgres"
  env                      = "prod"
  vpc_id                   = module.network.vpc_id
  private_subnet_ids       = module.network.private_subnet_ids
  instance_class           = var.db_instance_class
  multi_az                 = false
  allocated_storage_gb     = var.db_storage_gb
  max_allocated_storage_gb = var.db_max_storage_gb
  backup_retention_days    = var.backup_retention_days
  deletion_protection      = var.deletion_protection
  read_replica_count       = 0
}

# Public cluster-less ECS: one cluster shared by api and worker.
module "api" {
  source                     = "../../modules/ecs-service"
  env                        = "prod"
  vpc_id                     = module.network.vpc_id
  public_subnet_ids          = module.network.public_subnet_ids
  private_subnet_ids         = module.network.private_subnet_ids
  assign_public_ip           = true
  database_security_group_id = module.db.security_group_id
  cache_enabled              = false
  image                      = var.api_image
  desired_count              = var.api_min_count
  cpu                        = var.api_cpu
  memory                     = var.api_memory
  certificate_arn            = module.edge_cloudflare.certificate_arn
  alb_internal               = false
  alb_subnet_ids             = module.network.public_subnet_ids
  ingress_cidr_blocks        = data.cloudflare_ip_ranges.edge.ipv4_cidrs
  deletion_protection        = var.deletion_protection
  environment                = local.app_environment
  secret_arns                = merge(local.db_secret_arns, local.app_secret_arns)
  secret_kms_key_arns        = [module.db.kms_key_arn, aws_kms_key.secrets.arn]
  has_task_policy            = true
  task_policy_json           = data.aws_iam_policy_document.api_task.json
  autoscaling_min            = var.api_min_count
  autoscaling_max            = var.api_max_count
  autoscaling_cpu_target     = 60
}

module "worker" {
  source                     = "../../modules/ecs-service"
  env                        = "prod"
  container_name             = "worker"
  load_balanced              = false
  create_cluster             = false
  existing_cluster_name      = module.api.cluster_name
  vpc_id                     = module.network.vpc_id
  public_subnet_ids          = module.network.public_subnet_ids
  private_subnet_ids         = module.network.private_subnet_ids
  assign_public_ip           = true
  database_security_group_id = module.db.security_group_id
  cache_enabled              = false
  image                      = var.api_image
  desired_count              = var.worker_min_count
  cpu                        = var.worker_cpu
  memory                     = var.worker_memory
  environment                = merge(local.app_environment, { SPRING_PROFILES_ACTIVE = "worker,prod" })
  secret_arns                = merge(local.db_secret_arns, local.app_secret_arns)
  secret_kms_key_arns        = [module.db.kms_key_arn, aws_kms_key.secrets.arn]
  has_task_policy            = true
  task_policy_json           = data.aws_iam_policy_document.worker_task.json
  autoscaling_min            = var.worker_min_count
  autoscaling_max            = var.worker_max_count
  queue_name                 = module.notify_events.queue_name
}

data "cloudflare_ip_ranges" "edge" {}

# Cloudflare proxy + ACM cert on the ALB, same module as envs/prod (ADR-021).
module "edge_cloudflare" {
  source        = "../../modules/edge-cloudflare"
  env           = "prod"
  zone_id       = var.cloudflare_zone_id
  api_hostname  = "api.${var.domain_name}"
  alb_dns_name  = module.api.alb_dns_name
  origin_secret = module.api.origin_secret
}

module "budget" {
  source            = "../../modules/budgets"
  env               = "prod"
  monthly_limit_usd = var.monthly_budget_usd
  alert_emails      = var.alert_emails
}
