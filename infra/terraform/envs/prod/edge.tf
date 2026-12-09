# Edge is one of two modes. No domain: CloudFront default name + VPC origin to an internal ALB (cheapest secure option).
# Domain set: Cloudflare proxy + ACM cert on the ALB (ADR-021).
data "cloudflare_ip_ranges" "edge" {
  count = local.has_domain ? 1 : 0
}

module "edge_cdn" {
  source             = "../../modules/edge-cloudfront"
  count              = local.has_domain ? 0 : 1
  env                = "prod"
  origin_domain_name = module.api.alb_dns_name
  alb_arn            = module.api.alb_arn
  origin_secret      = module.api.origin_secret
}

# Staging shares this zone's single origin-lock ruleset. Its origin secret comes from the stg state output;
# the rule is added only once staging has applied (until then the map is empty and prod is unchanged).
data "terraform_remote_state" "stg" {
  backend = "s3"
  config = {
    bucket = "kovil-tfstate-007303174696"
    key    = "envs/stg/terraform.tfstate"
    region = "ap-northeast-2"
  }
}

module "edge_cloudflare" {
  source        = "../../modules/edge-cloudflare"
  count         = local.has_domain ? 1 : 0
  env           = "prod"
  zone_id       = var.cloudflare_zone_id
  api_hostname  = "api.${var.domain_name}"
  alb_dns_name  = module.api.alb_dns_name
  origin_secret = module.api.origin_secret
  extra_origin_hosts = try(data.terraform_remote_state.stg.outputs.origin_secret, null) == null ? {} : {
    "stg-api.kovilstyle.com" = data.terraform_remote_state.stg.outputs.origin_secret
  }
}
