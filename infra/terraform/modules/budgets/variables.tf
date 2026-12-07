variable "env" {
  type = string
}

variable "monthly_limit_usd" {
  type        = number
  description = "Monthly cost budget for this environment (ADR-045)."
}

variable "alert_emails" {
  type        = list(string)
  description = "Recipients of threshold alerts at 50, 80 and 100 percent."
}
