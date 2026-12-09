# Non-secret staging values. Account-specific values (zone, alert email, image digest) come from
# the STG_LOCAL_TFVARS secret, written to stg.local.tfvars by infra-apply/infra-plan.
vpc_cidr            = "10.30.0.0/16"
enable_nat          = false
db_instance_class   = "db.t4g.micro"
db_multi_az         = false
deletion_protection = false
api_cpu             = 512
api_memory          = 1024
api_hostname        = "stg-api.kovilstyle.com"
web_hostnames = {
  app     = "stg-app.kovilstyle.com"
  console = "stg-console.kovilstyle.com"
  seller  = "stg-seller.kovilstyle.com"
}
monthly_budget_usd = 75
