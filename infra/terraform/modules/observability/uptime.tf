# Route 53 health checks probe from AWS edge regions, independent of app DNS. Cheaper and code-free
# compared with Synthetics canaries. Health-check metrics and their alarms exist only in us-east-1.
resource "aws_route53_health_check" "uptime" {
  for_each          = var.uptime_targets
  fqdn              = each.key
  type              = "HTTPS"
  port              = 443
  resource_path     = each.value
  request_interval  = 30
  failure_threshold = 3
  measure_latency   = true

  tags = { Name = "kovil-${var.env}-uptime-${each.key}" }
}

resource "aws_sns_topic" "uptime" {
  provider = aws.us_east_1
  name     = "kovil-${var.env}-uptime-alerts"
}

resource "aws_sns_topic_subscription" "uptime_email" {
  provider  = aws.us_east_1
  for_each  = toset(var.alert_emails)
  topic_arn = aws_sns_topic.uptime.arn
  protocol  = "email"
  endpoint  = each.value
}

resource "aws_cloudwatch_metric_alarm" "uptime" {
  provider            = aws.us_east_1
  for_each            = var.uptime_targets
  alarm_name          = "kovil-${var.env}-uptime-${each.key}"
  alarm_description   = "Public endpoint https://${each.key}${each.value} failing health checks from multiple regions."
  namespace           = "AWS/Route53"
  metric_name         = "HealthCheckStatus"
  dimensions          = { HealthCheckId = aws_route53_health_check.uptime[each.key].id }
  statistic           = "Minimum"
  period              = 60
  evaluation_periods  = 2
  threshold           = 1
  comparison_operator = "LessThanThreshold"
  treat_missing_data  = "breaching"
  alarm_actions       = [aws_sns_topic.uptime.arn]
  ok_actions          = [aws_sns_topic.uptime.arn]
}
