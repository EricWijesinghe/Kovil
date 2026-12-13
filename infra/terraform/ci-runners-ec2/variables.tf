variable "region" {
  type    = string
  default = "ap-northeast-2"
}

variable "aws_account_id" {
  type    = string
  default = "007303174696"
}

# Existing kovil-ci VPC (created by infra/terraform/ci-runners, PR #470). Looked up, not owned here.
variable "vpc_name" {
  type    = string
  default = "kovil-ci"
}

variable "runner_count" {
  type    = number
  default = 0 # CI runs on free GitHub-hosted runners (public repo); fleet parked at zero to stop cost
}

# Docker Hub images the CI jobs pull, copied into kovil-ci-mirror/<path> by scripts/mirror-ci-images.sh.
variable "ci_mirror_images" {
  type = list(string)
  default = [
    "pgvector/pgvector:pg17",
    "valkey/valkey:8-alpine",
    "softwaremill/elasticmq-native:1.6.12",
    "wiremock/wiremock:3.13.1",
    "testcontainers/ryuk:0.14.0", # Testcontainers 2.0.5 default
    "eclipse-temurin:21-jdk",     # backend/Dockerfile base, pinned by digest there
  ]
}

variable "instance_types" {
  type    = list(string)
  default = ["c7i.xlarge", "c6i.xlarge", "m7i.xlarge"] # 4 vCPU: fits the 32-vCPU account quota until the increase lands
}

# Runner version and its linux-x64 tarball sha256 (verified against the GitHub release digest).
variable "runner_version" {
  type    = string
  default = "2.338.2"
}

variable "runner_sha256" {
  type    = string
  default = "baebf204307bac6193480852732f0aba2ae97b6c5597c244f4d5558390147c40"
}

variable "on_demand_base_capacity" {
  type    = number
  default = 0 # fleet parked at 0 (see runner_count)
}

variable "permissions_boundary_arn" {
  type        = string
  default     = "arn:aws:iam::088146583376:policy/kovil-cost-guardrail"
  description = "Permissions boundary of the runner role (KOVIL cost guardrail, managed outside terraform)."
}
