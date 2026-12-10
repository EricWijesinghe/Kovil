data "cloudflare_ip_ranges" "edge" {}

# Staging is a small, single-AZ copy of prod's shape. No NAT gateway: tasks sit in public subnets with public IPs
# and only accept traffic from the ALB; the ALB only admits Cloudflare ranges (ADR-020 amendment, docs/DEPLOY.md).
module "network" {
  source             = "../../modules/network"
  env                = "stg"
  vpc_cidr           = var.vpc_cidr
  enable_nat         = var.enable_nat
  single_nat_gateway = true
}

module "media" {
  source = "../../modules/s3-bucket"
  env    = "stg"
  name   = "media"
}

module "notify_events" {
  source            = "../../modules/sqs-queue"
  env               = "stg"
  name              = "notify-events"
  max_receive_count = 6
}

module "seller_events" {
  source = "../../modules/sqs-queue"
  env    = "stg"
  name   = "seller-events"
}

module "db" {
  source                   = "../../modules/rds-postgres"
  env                      = "stg"
  vpc_id                   = module.network.vpc_id
  private_subnet_ids       = module.network.private_subnet_ids
  instance_class           = var.db_instance_class
  multi_az                 = false
  allocated_storage_gb     = 20
  max_allocated_storage_gb = 50
  backup_retention_days    = 7
  deletion_protection      = var.deletion_protection
}

locals {
  # Non-secret config. The app reads these names (application-stg.yml, application.yml).
  app_environment = {
    SPRING_PROFILES_ACTIVE      = "stg"
    DATABASE_URL                = "jdbc:postgresql://${module.db.address}:${module.db.port}/kovil?sslmode=verify-full&sslrootcert=/etc/ssl/certs/rds-global-bundle.pem"
    DATABASE_USER               = "kovil"
    KOVIL_EVENTS_SQS_ENABLED    = "true"
    NOTIFY_EVENTS_QUEUE_URL     = module.notify_events.queue_url
    SELLER_EVENTS_QUEUE_URL     = module.seller_events.queue_url
    KOVIL_SCALE_VALKEY_ENABLED  = "false"
    KOVIL_CORS_ALLOWED_ORIGINS  = join(",", [for h in var.web_hostnames : "https://${h}"])
    KOVIL_CHECKOUT_APP_BASE_URL = "https://${var.web_hostnames.app}"
    KOVIL_CHECKOUT_API_BASE_URL = "https://${var.api_hostname}"
    KOVIL_TURNSTILE_SITE_KEY    = var.turnstile_site_key
  }

  # Fake or test values only. Created out of band in Secrets Manager under kovil/stg/* (see docs/ops/stg-testing.md).
  app_secret_names = {
    KOVIL_DATA_KEY                  = "kovil/stg/data-key"
    KOVIL_BLIND_INDEX_KEY           = "kovil/stg/blind-index-key"
    KOVIL_JWT_JWK                   = "kovil/stg/jwt-jwk"
    TURNSTILE_SECRET_KEY            = "kovil/stg/turnstile-secret-key"
    KOVIL_BOOTSTRAP_DEVELOPER_TOKEN = "kovil/stg/bootstrap-developer-token"
  }
}

data "aws_secretsmanager_secret" "app" {
  for_each = local.app_secret_names
  name     = each.value
}

module "api" {
  source                            = "../../modules/ecs-service"
  env                               = "stg"
  vpc_id                            = module.network.vpc_id
  public_subnet_ids                 = module.network.public_subnet_ids
  private_subnet_ids                = module.network.private_subnet_ids
  assign_public_ip                  = !var.enable_nat
  alb_internal                      = false
  alb_subnet_ids                    = module.network.public_subnet_ids
  database_security_group_id        = module.db.security_group_id
  image                             = var.api_image
  health_check_grace_period_seconds = 300
  desired_count                     = 1
  autoscaling_min                   = 1
  autoscaling_max                   = 1
  cpu                               = var.api_cpu
  memory                            = var.api_memory
  certificate_arn                   = aws_acm_certificate_validation.api.certificate_arn
  ingress_cidr_blocks               = data.cloudflare_ip_ranges.edge.ipv4_cidrs
  deletion_protection               = var.deletion_protection
  environment                       = local.app_environment
  secret_arns = merge(
    { DATABASE_PASSWORD = "${module.db.master_user_secret_arn}:password::" },
    { for k, s in data.aws_secretsmanager_secret.app : k => s.arn }
  )
  secret_kms_key_arns = [module.db.kms_key_arn]
}

module "budget" {
  source            = "../../modules/budgets"
  env               = "stg"
  monthly_limit_usd = var.monthly_budget_usd
  alert_emails      = var.alert_emails
}

module "observability" {
  providers = {
    aws           = aws
    aws.us_east_1 = aws.us_east_1
  }
  source                  = "../../modules/observability"
  env                     = "stg"
  alert_emails            = var.alert_emails
  monthly_limit_usd       = var.monthly_budget_usd
  alb_arn_suffix          = module.api.alb_arn_suffix
  target_group_arn_suffix = module.api.target_group_arn_suffix
  ecs_cluster_name        = module.api.cluster_name
  ecs_service_name        = module.api.service_name
  db_identifier           = module.db.identifier
  # Literal names from the events module naming (kovil-<env>-events-dlq); known at plan time.
  dlq_names          = ["kovil-stg-notify-events-dlq", "kovil-stg-seller-events-dlq"]
  sqs_queue_names    = ["kovil-stg-events", "kovil-stg-notify-events", "kovil-stg-seller-events"]
  api_log_group_name = "/kovil/stg/api"
  uptime_targets     = {} # no public uptime probes outside prod
}
