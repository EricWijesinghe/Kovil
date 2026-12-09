# Money-path error counters from the API's ECS JSON logs (log.logger / log.level fields).
# Refunds run under com.kovil.payment.*; ledger-style postings under com.kovil.settlement.*.
locals {
  money_domains = { payment = "com.kovil.payment.", settlement = "com.kovil.settlement." }
}

resource "aws_cloudwatch_log_metric_filter" "money_error" {
  for_each       = local.money_domains
  name           = "kovil-${var.env}-${each.key}-errors"
  log_group_name = var.api_log_group_name
  # Quoted terms are AND-ed substring matches on the raw JSON line (verified with aws logs test-metric-filter).
  pattern = "\"\\\"log.logger\\\":\\\"${each.value}\" \"\\\"log.level\\\":\\\"ERROR\\\"\""

  metric_transformation {
    name          = "${each.key}-errors"
    namespace     = "Kovil/${var.env}"
    value         = "1"
    default_value = "0"
  }
}

resource "aws_cloudwatch_metric_alarm" "money_error" {
  for_each            = local.money_domains
  alarm_name          = "kovil-${var.env}-${each.key}-errors"
  alarm_description   = "ERROR logs from ${each.value} (${each.key} path). Check request ids in the API log group."
  namespace           = "Kovil/${var.env}"
  metric_name         = "${each.key}-errors"
  statistic           = "Sum"
  period              = 300
  evaluation_periods  = 1
  threshold           = 0
  comparison_operator = "GreaterThanThreshold"
  treat_missing_data  = "notBreaching"
  alarm_actions       = [aws_sns_topic.alerts.arn]
  ok_actions          = [aws_sns_topic.alerts.arn]
}

resource "aws_cloudwatch_metric_alarm" "sqs_oldest_message" {
  for_each            = toset(var.sqs_queue_names)
  alarm_name          = "kovil-${var.env}-sqs-age-${each.value}"
  alarm_description   = "Oldest message in ${each.value} older than ${var.sqs_oldest_message_seconds}s: consumers stalled."
  namespace           = "AWS/SQS"
  metric_name         = "ApproximateAgeOfOldestMessage"
  dimensions          = { QueueName = each.value }
  statistic           = "Maximum"
  period              = 300
  evaluation_periods  = 2
  threshold           = var.sqs_oldest_message_seconds
  comparison_operator = "GreaterThanThreshold"
  treat_missing_data  = "notBreaching"
  alarm_actions       = [aws_sns_topic.alerts.arn]
  ok_actions          = [aws_sns_topic.alerts.arn]
}

resource "aws_cloudwatch_dashboard" "money" {
  dashboard_name = "kovil-${var.env}-money-and-queues"
  dashboard_body = jsonencode({
    widgets = [
      {
        type = "metric", x = 0, y = 0, width = 12, height = 6
        properties = {
          title = "Payment and settlement ERROR logs", view = "timeSeries", region = var.region, stat = "Sum", period = 300
          metrics = [
            ["Kovil/${var.env}", "payment-errors"],
            ["Kovil/${var.env}", "settlement-errors"],
          ]
        }
      },
      {
        type = "metric", x = 12, y = 0, width = 12, height = 6
        properties = {
          title   = "SQS oldest message age (s)", view = "timeSeries", region = var.region, stat = "Maximum", period = 300
          metrics = [for q in var.sqs_queue_names : ["AWS/SQS", "ApproximateAgeOfOldestMessage", "QueueName", q]]
        }
      },
      {
        type = "metric", x = 0, y = 6, width = 24, height = 6
        properties = {
          title   = "Uptime health (1 = healthy)", view = "timeSeries", region = "us-east-1", stat = "Minimum", period = 60
          metrics = [for id in values(aws_route53_health_check.uptime) : ["AWS/Route53", "HealthCheckStatus", "HealthCheckId", id.id]]
        }
      },
    ]
  })
}
