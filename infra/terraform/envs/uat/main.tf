data "cloudflare_ip_ranges" "edge" {}

module "network" {
  source             = "../../modules/network"
  env                = "uat"
  vpc_cidr           = var.vpc_cidr
  single_nat_gateway = var.single_nat_gateway
}

module "media" {
  source = "../../modules/s3-bucket"
  env    = "uat"
  name   = "media"
}

module "notify_events" {
  source            = "../../modules/sqs-queue"
  env               = "uat"
  name              = "notify-events"
  max_receive_count = 6
}

module "events" {
  source = "../../modules/sqs-queue"
  env    = "uat"
  name   = "events"
}

module "seller_events" {
  source = "../../modules/sqs-queue"
  env    = "uat"
  name   = "seller-events"
}

module "db" {
  source              = "../../modules/rds-postgres"
  env                 = "uat"
  vpc_id              = module.network.vpc_id
  private_subnet_ids  = module.network.private_subnet_ids
  instance_class      = var.db_instance_class
  multi_az            = var.db_multi_az
  deletion_protection = var.deletion_protection
}

module "api" {
  source                     = "../../modules/ecs-service"
  env                        = "uat"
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
    SPRING_PROFILES_ACTIVE = "uat"
    DB_HOST                = module.db.endpoint
  }
  secret_arns = {
    DB_PASSWORD = "${module.db.master_user_secret_arn}:password::"
  }
}

module "edge" {
  source        = "../../modules/edge-cloudflare"
  env           = "uat"
  zone_id       = var.cloudflare_zone_id
  api_hostname  = var.api_hostname
  alb_dns_name  = module.api.alb_dns_name
  origin_secret = module.api.origin_secret
}

module "budget" {
  source            = "../../modules/budgets"
  env               = "uat"
  monthly_limit_usd = var.monthly_budget_usd
  alert_emails      = var.alert_emails
}
