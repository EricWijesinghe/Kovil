# Placeholder values only (example.com, zero IDs). Real values come from the owner's secure store.
aws_account_id      = "111111111111"
vpc_cidr            = "10.30.0.0/16"
single_nat_gateway  = true
db_instance_class   = "db.t4g.small"
db_multi_az         = false
deletion_protection = false
api_image           = "000000000000.dkr.ecr.ap-northeast-2.amazonaws.com/kovil-api@sha256:0000000000000000000000000000000000000000000000000000000000000000"
api_desired_count   = 1
certificate_arn     = "arn:aws:acm:ap-northeast-2:111111111111:certificate/00000000-0000-0000-0000-000000000000"
cloudflare_zone_id  = "00000000000000000000000000000000"
api_hostname        = "api-stg.example.com"
monthly_budget_usd  = 100
alert_emails        = ["ops@example.com"]
