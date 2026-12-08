data "cloudflare_ip_ranges" "edge" {}

module "network" {
  source             = "../../modules/network"
  env                = "prod"
  vpc_cidr           = var.vpc_cidr
  single_nat_gateway = var.single_nat_gateway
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

module "events" {
  source = "../../modules/sqs-queue"
  env    = "prod"
  name   = "events"
}

module "seller_events" {
  source = "../../modules/sqs-queue"
  env    = "prod"
  name   = "seller-events"
}

module "db" {
  source              = "../../modules/rds-postgres"
  env                 = "prod"
  vpc_id              = module.network.vpc_id
  private_subnet_ids  = module.network.private_subnet_ids
  instance_class      = var.db_instance_class
  multi_az            = var.db_multi_az
  deletion_protection = var.deletion_protection
  # 30 days: PITR window (point-in-time restore works while retention > 0).
  backup_retention_days = 30
}

module "api" {
  source                     = "../../modules/ecs-service"
  env                        = "prod"
  vpc_id                     = module.network.vpc_id
  public_subnet_ids          = module.network.public_subnet_ids
  private_subnet_ids         = module.network.private_subnet_ids
  database_security_group_id = module.db.security_group_id
  image                      = var.api_image
  desired_count              = var.api_desired_count
  certificate_arn            = var.certificate_arn
  ingress_cidr_blocks        = data.cloudflare_ip_ranges.edge.ipv4_cidrs
  deletion_protection        = var.deletion_protection
  environment = {
    SPRING_PROFILES_ACTIVE = "prod"
    DB_HOST                = module.db.endpoint
  }
  secret_arns = {
    DB_PASSWORD = "${module.db.master_user_secret_arn}:password::"
  }
}

module "edge" {
  source        = "../../modules/edge-cloudflare"
  env           = "prod"
  zone_id       = var.cloudflare_zone_id
  api_hostname  = var.api_hostname
  alb_dns_name  = module.api.alb_dns_name
  origin_secret = module.api.origin_secret
}

module "budget" {
  source            = "../../modules/budgets"
  env               = "prod"
  monthly_limit_usd = var.monthly_budget_usd
  alert_emails      = var.alert_emails
}

module "observability" {
  source = "../../modules/observability"
  providers = {
    aws           = aws
    aws.us_east_1 = aws.us_east_1
  }
  env                     = "prod"
  alert_emails            = var.alert_emails
  monthly_limit_usd       = var.monthly_budget_usd
  alb_arn_suffix          = module.api.alb_arn_suffix
  target_group_arn_suffix = module.api.target_group_arn_suffix
  ecs_cluster_name        = module.api.cluster_name
  ecs_service_name        = module.api.service_name
  db_identifier           = module.db.identifier
  # Literal names from the events module naming (kovil-<env>-events-dlq); known at plan time.
  dlq_names = ["kovil-prod-events-dlq", "kovil-prod-seller-events-dlq"]
  # Literal names (kovil-<env>-<name>) for plan-time for_each.
  sqs_queue_names    = ["kovil-prod-events", "kovil-prod-notify-events", "kovil-prod-seller-events"]
  api_log_group_name = "/kovil/prod/api"
  uptime_targets = {
    (var.api_hostname)       = "/actuator/health"
    "kovilstyle.com"         = "/"
    "www.kovilstyle.com"     = "/"
    "app.kovilstyle.com"     = "/"
    "console.kovilstyle.com" = "/"
  }
}
