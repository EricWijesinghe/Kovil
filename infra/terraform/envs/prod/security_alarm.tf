# App logs "SECURITY ALARM" on security events. Any hit in the API or worker log groups pages the alerts topic.
locals {
  security_alarm_log_groups = {
    api    = module.api.log_group_name
    worker = module.worker.log_group_name
  }
}

resource "aws_cloudwatch_log_metric_filter" "security_alarm" {
  for_each       = local.security_alarm_log_groups
  name           = "kovil-prod-security-alarm-${each.key}"
  log_group_name = each.value
  pattern        = "\"SECURITY ALARM\""

  metric_transformation {
    name          = "SecurityAlarm"
    namespace     = "Kovil/Security"
    value         = "1"
    default_value = "0"
  }
}

resource "aws_cloudwatch_metric_alarm" "security_alarm" {
  alarm_name          = "kovil-prod-security-alarm"
  alarm_description   = "App logged SECURITY ALARM (API or worker)."
  namespace           = "Kovil/Security"
  metric_name         = "SecurityAlarm"
  statistic           = "Sum"
  period              = 300
  evaluation_periods  = 1
  threshold           = 1
  comparison_operator = "GreaterThanOrEqualToThreshold"
  treat_missing_data  = "notBreaching"
  alarm_actions       = [module.observability.alerts_topic_arn]
}
