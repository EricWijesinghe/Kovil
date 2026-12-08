output "api_hostname" {
  value = cloudflare_dns_record.api.name
}

output "certificate_arn" {
  value = aws_acm_certificate_validation.api.certificate_arn
}
