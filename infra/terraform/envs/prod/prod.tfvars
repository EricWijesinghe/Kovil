# Placeholders only (example.com, zero digest). Real values go in prod.local.tfvars (gitignored).
# scripts/deploy-first-time.sh refuses to apply while placeholders are in effect.
vpc_cidr              = "10.20.0.0/16"
db_instance_class     = "db.t4g.small"
db_multi_az           = false # MVP: single-AZ (owner/DODA cost review 2026-12-10)
backup_retention_days = 35
deletion_protection   = true
cache_node_type       = "cache.t4g.micro"
api_image             = "000000000000.dkr.ecr.ap-northeast-2.amazonaws.com/kovil-api@sha256:0000000000000000000000000000000000000000000000000000000000000000"
api_desired_count     = 1 # MVP: 1 task, autoscaling adds more under load
api_cpu               = 1024
api_memory            = 2048
worker_desired_count  = 1
worker_cpu            = 512
worker_memory         = 1024
juso_base_url         = "https://business.juso.go.kr/addrlink/addrLinkApi.do"
monthly_budget_usd    = 650
alert_emails          = ["ops@example.com"]
