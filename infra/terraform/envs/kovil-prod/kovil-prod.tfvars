# Placeholders only. Real values go in kovil-prod.local.tfvars (gitignored) or the workflow's secrets.
aws_account_id        = "088146583376"
region                = "ap-northeast-2"
domain_name           = "example.com"
cloudflare_account_id = "00000000000000000000000000000000"
cloudflare_zone_id    = "00000000000000000000000000000000"
api_image             = "000000000000.dkr.ecr.ap-northeast-2.amazonaws.com/kovil-api@sha256:0000000000000000000000000000000000000000000000000000000000000000"
alert_emails          = ["owner@example.com"]
