variable "aws_account_id" {
  type        = string
  description = "Target account (the owner's single account for the first deploy). No default on purpose (T19-03)."
}

variable "region" {
  type    = string
  default = "ap-northeast-2"
}

variable "github_repo" {
  type        = string
  description = "owner/name allowed to assume the CI roles."
}

variable "ecr_repository_name" {
  type    = string
  default = "kovil-api"
}
