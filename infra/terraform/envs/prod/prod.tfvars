# Placeholder values only (example.com, zero IDs). Real values come from the owner's secure store.
aws_account_id      = "333333333333"
vpc_cidr            = "10.40.0.0/16"
single_nat_gateway  = false
db_instance_class   = "db.t4g.medium"
db_multi_az         = true
deletion_protection = true
api_image           = "000000000000.dkr.ecr.ap-northeast-2.amazonaws.com/kovil-api@sha256:0000000000000000000000000000000000000000000000000000000000000000"
api_desired_count   = 2
certificate_arn     = "arn:aws:acm:ap-northeast-2:333333333333:certificate/00000000-0000-0000-0000-000000000000"
cloudflare_zone_id  = "00000000000000000000000000000000"
api_hostname        = "api.example.com"
monthly_budget_usd  = 600
alert_emails        = ["ops@example.com"]
