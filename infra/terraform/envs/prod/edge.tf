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

module "edge_cloudflare" {
  source        = "../../modules/edge-cloudflare"
  count         = local.has_domain ? 1 : 0
  env           = "prod"
  zone_id       = var.cloudflare_zone_id
  api_hostname  = "api.${var.domain_name}"
  alb_dns_name  = module.api.alb_dns_name
  origin_secret = module.api.origin_secret
}
