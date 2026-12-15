# Default: filtered to the KOVIL cost-allocation tag, so other workloads in a shared account do not count.
# Prereq for the tag filter (owner, once): Billing console > Cost allocation tags > activate `Project` (up to 24 h).
# A dedicated account (envs/kovil-prod) sets filter_by_project_tag = false: untagged lines (public IPv4, data transfer)
# then count too, and the limit can equal the real estimate.
resource "aws_budgets_budget" "monthly" {
  name         = "kovil-${var.env}-monthly"
  budget_type  = "COST"
  limit_amount = tostring(var.monthly_limit_usd)
  limit_unit   = "USD"
  time_unit    = "MONTHLY"

  dynamic "cost_filter" {
    for_each = var.filter_by_project_tag ? [1] : []
    content {
      name   = "TagKeyValue"
      values = ["user:Project$KOVIL"]
    }
  }

  cost_types {
    include_tax = var.include_tax
  }

  dynamic "notification" {
    for_each = var.actual_thresholds
    content {
      comparison_operator        = "GREATER_THAN"
      threshold                  = notification.value
      threshold_type             = "PERCENTAGE"
      notification_type          = "ACTUAL"
      subscriber_email_addresses = var.alert_emails
    }
  }

  dynamic "notification" {
    for_each = var.forecast_thresholds
    content {
      comparison_operator        = "GREATER_THAN"
      threshold                  = notification.value
      threshold_type             = "PERCENTAGE"
      notification_type          = "FORECASTED"
      subscriber_email_addresses = var.alert_emails
    }
  }
}
