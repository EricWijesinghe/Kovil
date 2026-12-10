locals {
  has_domain = var.domain_name != null
  # Config only: app reads these names (application-prod.yml, deploy-notes.md). Secrets come via ECS secrets below.
  app_environment = {
    SPRING_PROFILES_ACTIVE   = "prod"
    DATABASE_URL             = "jdbc:postgresql://${module.db.address}:${module.db.port}/kovil?sslmode=verify-full&sslrootcert=/etc/ssl/certs/rds-global-bundle.pem"
    DATABASE_USER            = "kovil"
    KOVIL_EVENTS_SQS_ENABLED = "true"
    NOTIFY_EVENTS_QUEUE_URL  = module.notify_events.queue_url
    SELLER_EVENTS_QUEUE_URL  = module.seller_events.queue_url
    JUSO_BASE_URL            = var.juso_base_url
    # Valkey read-through cache and shared rate limits (kovil.scale.valkey.*). Flag stays false until the
    # cache-cdn load gate passes on staging; the app falls back to the database and local buckets either way.
    VALKEY_HOST                = module.cache.primary_endpoint_address
    KOVIL_SCALE_VALKEY_ENABLED = "false"
    KOVIL_TURNSTILE_SITE_KEY   = var.turnstile_site_key
  }
  db_secret_arns = {
    DATABASE_PASSWORD = "${module.db.master_user_secret_arn}:password::"
  }
}

# Stops the apply before a domain is set without the cert or zone it needs.
resource "terraform_data" "domain_inputs" {
  lifecycle {
    precondition {
      condition     = !local.has_domain || var.cloudflare_zone_id != null
      error_message = "domain_name is set: cloudflare_zone_id is required."
    }
  }
}

module "network" {
  source             = "../../modules/network"
  env                = "prod"
  vpc_cidr           = var.vpc_cidr
  enable_nat         = var.enable_nat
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
  multi_az                 = var.db_multi_az
  allocated_storage_gb     = 100
  max_allocated_storage_gb = 200
  backup_retention_days    = var.backup_retention_days
  deletion_protection      = var.deletion_protection
}

module "cache" {
  source             = "../../modules/elasticache-valkey"
  env                = "prod"
  vpc_id             = module.network.vpc_id
  private_subnet_ids = module.network.private_subnet_ids
  node_type          = var.cache_node_type
}

# API and worker share one image and one cluster. Tasks run in private subnets (no public IPs). Egress goes through
# the single NAT gateway; AWS traffic uses the S3 gateway endpoint. Inbound: ALB only (api), none (worker).
module "api" {
  source                     = "../../modules/ecs-service"
  env                        = "prod"
  vpc_id                     = module.network.vpc_id
  public_subnet_ids          = module.network.public_subnet_ids
  private_subnet_ids         = module.network.private_subnet_ids
  assign_public_ip           = false
  database_security_group_id = module.db.security_group_id
  cache_security_group_id    = module.cache.security_group_id
  cache_enabled              = true
  image                      = var.api_image
  desired_count              = var.api_desired_count
  autoscaling_min            = var.api_desired_count
  cpu                        = var.api_cpu
  memory                     = var.api_memory
  certificate_arn            = local.has_domain ? module.edge_cloudflare[0].certificate_arn : null
  # Domain mode: internet-facing ALB in public subnets, Cloudflare ranges only. No domain: internal ALB in
  # private subnets, reached by the CloudFront VPC origin from inside the VPC.
  alb_internal        = !local.has_domain
  alb_subnet_ids      = local.has_domain ? module.network.public_subnet_ids : module.network.private_subnet_ids
  ingress_cidr_blocks = local.has_domain ? data.cloudflare_ip_ranges.edge[0].ipv4_cidrs : [var.vpc_cidr]
  deletion_protection = var.deletion_protection
  environment         = local.app_environment
  secret_arns         = merge(local.db_secret_arns, local.app_secret_arns)
  secret_kms_key_arns = [module.db.kms_key_arn, aws_kms_key.secrets.arn]
  has_task_policy     = true
  task_policy_json    = data.aws_iam_policy_document.api_task.json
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
  assign_public_ip           = false
  database_security_group_id = module.db.security_group_id
  cache_security_group_id    = module.cache.security_group_id
  cache_enabled              = true
  image                      = var.api_image
  desired_count              = var.worker_desired_count
  cpu                        = var.worker_cpu
  memory                     = var.worker_memory
  environment                = merge(local.app_environment, { SPRING_PROFILES_ACTIVE = "worker,prod" })
  secret_arns                = merge(local.db_secret_arns, local.app_secret_arns)
  secret_kms_key_arns        = [module.db.kms_key_arn, aws_kms_key.secrets.arn]
  has_task_policy            = true
  task_policy_json           = data.aws_iam_policy_document.worker_task.json
  autoscaling_min            = var.worker_desired_count
  autoscaling_max            = var.worker_max_count
  queue_name                 = module.notify_events.queue_name
}

module "budget" {
  source            = "../../modules/budgets"
  env               = "prod"
  monthly_limit_usd = var.monthly_budget_usd
  alert_emails      = var.alert_emails
}

module "observability" {
  providers = {
    aws           = aws
    aws.us_east_1 = aws.us_east_1
  }
  source                  = "../../modules/observability"
  env                     = "prod"
  alert_emails            = var.alert_emails
  monthly_limit_usd       = var.monthly_budget_usd
  alb_arn_suffix          = module.api.alb_arn_suffix
  target_group_arn_suffix = module.api.target_group_arn_suffix
  ecs_cluster_name        = module.api.cluster_name
  ecs_service_name        = module.api.service_name
  db_identifier           = module.db.identifier
  # Literal names (known at plan time). The notify DLQ pages the owner (docs/DEPLOY-notes.md ops alarms).
  dlq_names = ["kovil-prod-notify-events-dlq", "kovil-prod-seller-events-dlq"]
  # Literal names (kovil-<env>-<name>) for plan-time for_each.
  sqs_queue_names    = ["kovil-prod-events", "kovil-prod-notify-events", "kovil-prod-seller-events"]
  api_log_group_name = "/kovil/prod/api"
  uptime_targets = {
    "api.${var.domain_name}" = "/actuator/health"
    "kovilstyle.com"         = "/"
    "www.kovilstyle.com"     = "/"
    "app.kovilstyle.com"     = "/"
    "console.kovilstyle.com" = "/"
  }
}

module "backup" {
  source        = "../../modules/backup"
  env           = "prod"
  resource_arns = [module.db.arn]
}
