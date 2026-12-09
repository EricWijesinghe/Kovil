variable "env" {
  type = string
}

variable "region" {
  type    = string
  default = "ap-northeast-2"
}

variable "alert_emails" {
  type        = list(string)
  description = "Recipients of alarm and billing notifications (confirm the SNS subscription email once after first apply)."
}

variable "monthly_limit_usd" {
  type        = number
  description = "Monthly budget; billing alarms fire at 80 and 100 percent of this (ADR-045)."
}

variable "alb_arn_suffix" {
  type        = string
  description = "CloudWatch LoadBalancer dimension (app/<name>/<id>) of the API ALB."
}

variable "target_group_arn_suffix" {
  type        = string
  description = "Target group arn suffix, for healthy-host checks."
}

variable "ecs_cluster_name" {
  type = string
}

variable "ecs_service_name" {
  type = string
}

variable "db_identifier" {
  type        = string
  description = "RDS instance identifier (kovil-<env>)."
}

variable "dlq_names" {
  type        = list(string)
  description = "Dead-letter queue names. Literal list (not ARNs) so for_each is known at plan time."
}

variable "alb_5xx_threshold" {
  type    = number
  default = 10
}

variable "alb_p95_latency_seconds" {
  type    = number
  default = 1
}

variable "ecs_cpu_threshold_percent" {
  type    = number
  default = 80
}

variable "ecs_memory_threshold_percent" {
  type    = number
  default = 80
}

variable "rds_cpu_threshold_percent" {
  type    = number
  default = 80
}

variable "rds_connections_threshold" {
  type        = number
  default     = 60
  description = "Set below the instance max_connections for the class (db.t4g.micro ~ 87)."
}

variable "rds_free_storage_threshold_bytes" {
  type    = number
  default = 5368709120 # 5 GiB
}

variable "api_log_group_name" {
  type        = string
  description = "API container log group (ECS JSON logs). Literal, e.g. /kovil/prod/api."
}

variable "sqs_queue_names" {
  type        = list(string)
  description = "Main (non-DLQ) queue names for oldest-message-age alarms. Literal list for plan-time for_each."
}

variable "sqs_oldest_message_seconds" {
  type    = number
  default = 900
}

variable "uptime_targets" {
  type        = map(string)
  description = "Public hostname => HTTPS path for Route 53 health checks."
}
