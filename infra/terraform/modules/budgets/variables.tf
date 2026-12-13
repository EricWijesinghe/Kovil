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

variable "filter_by_project_tag" {
  type        = bool
  default     = true
  description = "Count only Project=KOVIL tagged cost (shared account). False = whole account (dedicated KOVIL account)."
}

variable "include_tax" {
  type        = bool
  default     = true
  description = "Count tax (Korean VAT 10%) against the limit."
}

variable "actual_thresholds" {
  type        = list(number)
  default     = [50, 80, 100]
  description = "Percent of the limit at which actual spend sends an alert."
}

variable "forecast_thresholds" {
  type        = list(number)
  default     = []
  description = "Percent of the limit at which forecast month-end spend sends an alert."
}
