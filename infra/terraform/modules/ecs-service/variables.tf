variable "env" {
  type = string
}

variable "region" {
  type    = string
  default = "ap-northeast-2"
}

variable "vpc_id" {
  type = string
}

variable "database_security_group_id" {
  type        = string
  description = "RDS security group; the task SG gets 5432 access to it."
}

variable "cache_security_group_id" {
  type        = string
  default     = null
  description = "Valkey security group; the task SG gets 6379 access to it when cache_enabled."
}

# Explicit flag: a null check on the SG id fails at plan time when the cache is created in the same apply.
variable "cache_enabled" {
  type    = bool
  default = false
}

variable "public_subnet_ids" {
  type = list(string)
}

variable "private_subnet_ids" {
  type = list(string)
}

variable "assign_public_ip" {
  type        = bool
  default     = false
  description = "True = tasks run in public subnets with a public IP and no NAT (prod launch). Inbound is still only from the ALB."
}

variable "image" {
  type        = string
  description = "Digest-pinned image reference (ADR-025); never a mutable tag."
}

variable "container_name" {
  type    = string
  default = "api"
}

variable "container_port" {
  type    = number
  default = 8080
}

variable "cpu" {
  type    = number
  default = 512
}

variable "memory" {
  type    = number
  default = 1024
}

variable "desired_count" {
  type        = number
  description = "1 in dev/stg/uat, 2+ across AZs in prod (ADR-024)."
}

variable "load_balanced" {
  type        = bool
  default     = true
  description = "False = no ALB, target group or listener (worker service)."
}

variable "health_check_grace_period_seconds" {
  type        = number
  default     = 300
  description = "ECS health check grace period for load-balanced services. Spring Boot takes ~65s to start."
}

variable "create_cluster" {
  type        = bool
  default     = true
  description = "Only one service per env creates the cluster; others pass existing_cluster_name."
}

variable "existing_cluster_name" {
  type    = string
  default = null
}

variable "health_check_path" {
  type    = string
  default = "/actuator/health/readiness"
}

variable "certificate_arn" {
  type        = string
  default     = null
  description = "ACM cert ARN. Null = HTTP-only ALB behind CloudFront (no-domain launch, docs/DEPLOY.md). Set = HTTPS listener."
}

variable "ingress_cidr_blocks" {
  type        = list(string)
  default     = []
  description = "Source CIDRs allowed to reach the ALB: Cloudflare ranges (domain mode) or the VPC CIDR (VPC origin)."
}

variable "alb_internal" {
  type        = bool
  default     = false
  description = "True = internal ALB (CloudFront VPC origin, no-domain mode). False = internet-facing (Cloudflare mode)."
}

variable "alb_subnet_ids" {
  type        = list(string)
  default     = null
  description = "ALB subnets. Null = public_subnet_ids."
}

variable "environment" {
  type        = map(string)
  default     = {}
  description = "Non-secret runtime config."
}

variable "secret_arns" {
  type        = map(string)
  default     = {}
  description = "Env var name -> Secrets Manager ARN (optionally with :key:: suffix) injected at task start."
}

variable "secret_kms_key_arns" {
  type        = list(string)
  default     = []
  description = "CMKs that encrypt the injected secrets; the execution role gets kms:Decrypt on them."
}

variable "has_task_policy" {
  type    = bool
  default = false
}

variable "task_policy_json" {
  type        = string
  default     = null
  description = "Inline policy for the task role (S3, SQS, KMS). Null = no AWS permissions."
}

variable "deletion_protection" {
  type    = bool
  default = true
}

variable "autoscaling_min" {
  type    = number
  default = 2
}

variable "autoscaling_max" {
  type    = number
  default = 10
}

variable "autoscaling_cpu_target" {
  type    = number
  default = 60
}

variable "autoscaling_request_target" {
  type        = number
  default     = 1000
  description = "ALBRequestCountPerTarget target (requests per task per minute). Load-balanced services only."
}

variable "queue_name" {
  type        = string
  default     = null
  description = "SQS queue name for worker step scaling on ApproximateNumberOfMessagesVisible. Null = no queue scaling."
}

variable "queue_scale_out_threshold" {
  type        = number
  default     = 100
  description = "Visible messages above which the worker scales out."
}
