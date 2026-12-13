# Lightest auto-scaling stack for KOVIL's own account (088146583376). Costs and rationale: docs/runbooks/deploy-kovil-account.md.
#   - ONE ECS Fargate service, ARM64, 0.5 vCPU / 1 GB: HTTP API and background worker (outbox relay, SQS consumer,
#     schedulers) in the same JVM. CPU target tracking, min 1 / max 2. Every background job claims rows with
#     FOR UPDATE SKIP LOCKED + a lease, so two tasks never double-process.
#   - No ALB, no NAT: Cloudflare Tunnel. A cloudflared sidecar dials out to Cloudflare (7844) once the app is ready;
#     the task has a public IPv4 for egress only and its security group has NO ingress rule. The connector's health
#     check probes app readiness, so ECS replaces a hung task and the circuit breaker rolls back a bad image.
#   - RDS PostgreSQL db.t4g.micro, single-AZ, private subnets, no replica; no ElastiCache (Valkey flag off).
#   - One customer-managed KMS key for the whole stack (logs, RDS, S3, SQS, secrets).
# Config contract is identical to envs/prod (same env var and secret names as backend application-prod.yml).

locals {
  app_environment = {
    SPRING_PROFILES_ACTIVE   = "prod"
    DATABASE_URL             = "jdbc:postgresql://${module.db.address}:${module.db.port}/kovil?sslmode=verify-full&sslrootcert=/etc/ssl/certs/rds-global-bundle.pem"
    DATABASE_USER            = "kovil"
    KOVIL_EVENTS_SQS_ENABLED = "true"
    # Worker role runs inside the API task (kovil.events.sqs.worker-enabled). Same switch application-worker.yml sets,
    # minus web-application-type: none, so this JVM serves HTTP and relays/consumes events.
    KOVIL_EVENTS_SQS_WORKER_ENABLED = "true"
    NOTIFY_EVENTS_QUEUE_URL         = module.notify_events.queue_url
    SELLER_EVENTS_QUEUE_URL         = module.seller_events.queue_url
    JUSO_BASE_URL                   = var.juso_base_url
    KOVIL_SCALE_VALKEY_ENABLED      = "false"
    KOVIL_TURNSTILE_SITE_KEY        = var.turnstile_site_key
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
  source      = "../../modules/s3-bucket"
  env         = "prod"
  name        = "media"
  kms_key_arn = aws_kms_key.stack.arn
}

module "notify_events" {
  source            = "../../modules/sqs-queue"
  env               = "prod"
  name              = "notify-events"
  max_receive_count = 6
  kms_key_arn       = aws_kms_key.stack.arn
}

module "seller_events" {
  source      = "../../modules/sqs-queue"
  env         = "prod"
  name        = "seller-events"
  kms_key_arn = aws_kms_key.stack.arn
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
  kms_key_arn              = aws_kms_key.stack.arn
}

# Cloudflare Tunnel: api.<domain> -> tunnel -> cloudflared sidecar -> app on localhost:8080.
module "edge_tunnel" {
  source       = "../../modules/edge-cloudflare-tunnel"
  env          = "prod"
  account_id   = var.cloudflare_account_id
  zone_id      = var.cloudflare_zone_id
  api_hostname = "api.${var.domain_name}"
  kms_key_arn  = aws_kms_key.stack.arn
}

module "api" {
  source                     = "../../modules/ecs-service"
  env                        = "prod"
  vpc_id                     = module.network.vpc_id
  public_subnet_ids          = module.network.public_subnet_ids
  private_subnet_ids         = module.network.private_subnet_ids
  assign_public_ip           = true
  load_balanced              = false
  cloudflare_tunnel          = true
  tunnel_token_secret_arn    = module.edge_tunnel.token_secret_arn
  kms_key_arn                = aws_kms_key.stack.arn
  database_security_group_id = module.db.security_group_id
  cache_enabled              = false
  image                      = var.api_image
  desired_count              = var.api_min_count
  cpu                        = var.api_cpu
  memory                     = var.api_memory
  deletion_protection        = var.deletion_protection
  environment                = local.app_environment
  secret_arns                = merge(local.db_secret_arns, local.app_secret_arns)
  secret_kms_key_arns        = [aws_kms_key.stack.arn]
  has_task_policy            = true
  task_policy_json           = data.aws_iam_policy_document.api_task.json
  permissions_boundary_arn   = data.aws_iam_policy.boundary.arn
  autoscale_on_cpu           = true
  autoscaling_min            = var.api_min_count
  autoscaling_max            = var.api_max_count
  autoscaling_cpu_target     = 60
}

# Stack budget, ex-VAT, limit = the estimate (runbook cost table). The account also runs unmanaged workloads (~$105/mo,
# untagged), so the budget counts only Project=KOVIL-tagged cost; the owner's account-wide budgets (kovil-monthly-cost
# $200, kovil-hard-stop $250 with an IAM deny action) cover the total. Alerts on actual or forecast spend over the limit.
module "budget" {
  source                = "../../modules/budgets"
  env                   = "prod"
  monthly_limit_usd     = var.monthly_budget_usd
  alert_emails          = var.alert_emails
  filter_by_project_tag = true
  include_tax           = false
  actual_thresholds     = [100]
  forecast_thresholds   = [100]
}
