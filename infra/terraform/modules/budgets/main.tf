# Filtered to the KOVIL cost-allocation tag, so other workloads in the shared account do not count.
# Prereq (owner, once): Billing console > Cost allocation tags > activate `Project` (takes up to 24 h to appear).
resource "aws_budgets_budget" "monthly" {
  name         = "kovil-${var.env}-monthly"
  budget_type  = "COST"
  limit_amount = tostring(var.monthly_limit_usd)
  limit_unit   = "USD"
  time_unit    = "MONTHLY"

  cost_filter {
    name   = "TagKeyValue"
    values = ["user:Project$KOVIL"]
  }

  dynamic "notification" {
    for_each = [50, 80, 100]
    content {
      comparison_operator        = "GREATER_THAN"
      threshold                  = notification.value
      threshold_type             = "PERCENTAGE"
      notification_type          = "ACTUAL"
      subscriber_email_addresses = var.alert_emails
    }
  }
}
