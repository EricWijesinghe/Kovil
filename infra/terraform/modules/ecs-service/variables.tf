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

variable "kms_key_arn" {
  type        = string
  default     = null
  description = "Existing CMK for the log group (its policy must allow logs.<region>.amazonaws.com). Null = create one per service."
}

variable "autoscale_on_cpu" {
  type        = bool
  default     = false
  description = "CPU target tracking for a service without an ALB (load_balanced = false). Load-balanced services always get it."
}

# Cloudflare Tunnel ingress (no ALB, no inbound port). Adds an init container (edge-tools: copies a static busybox
# into a task volume) and a cloudflared connector that waits for app readiness before joining the tunnel.
variable "cloudflare_tunnel" {
  type        = bool
  default     = false
  description = "Run the Cloudflare Tunnel sidecars. A known bool (not derived from the secret ARN, which is unknown on first plan)."
}

variable "tunnel_token_secret_arn" {
  type        = string
  default     = null
  description = "Secrets Manager ARN holding the Cloudflare Tunnel token. Required when cloudflare_tunnel = true."
}

variable "cloudflared_image" {
  type        = string
  default     = "docker.io/cloudflare/cloudflared:2026.12.0@sha256:cfe98613e211b393c5dd7dfd7adc4d302a16d87d7601b5f193edf343cc1e0254"
  description = "cloudflared image, pinned by multi-arch index digest (arm64 included). Distroless, user 65532."
}

variable "tools_image" {
  type        = string
  default     = "public.ecr.aws/docker/library/busybox:1.37-musl@sha256:f6a95d611e0a8780fabdb2aec43e31275b2720dfefa3e41b16835bfc42454478"
  description = "Init image whose /bin/busybox is static (musl variant), so it runs inside the distroless cloudflared image."
}

variable "sidecar_memory" {
  type        = map(number)
  default     = { cloudflared = 96, tools = 16 }
  description = "Hard memory limits (MiB) for the tunnel containers; the app container gets the rest of the task memory."
}

# IAM permissions boundary for every role this module creates (KOVIL account: kovil-cost-guardrail, managed outside
# terraform). null = no boundary (legacy envs only).
variable "permissions_boundary_arn" {
  type    = string
  default = null
  validation {
    condition     = var.permissions_boundary_arn == null || can(regex("^arn:aws:iam::[0-9]{12}:policy/.+$", var.permissions_boundary_arn))
    error_message = "permissions_boundary_arn must be an IAM policy ARN."
  }
}
