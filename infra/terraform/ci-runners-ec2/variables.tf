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
  default = 10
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
  default = 10 # all on-demand until spot quota is raised (spot launches fail MaxSpotInstanceCountExceeded)
}
