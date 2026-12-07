variable "aws_account_id" {
  type        = string
  description = "Target account (kovil-nonprod or kovil-prod). No default on purpose (T19-03)."
}

variable "region" {
  type    = string
  default = "ap-northeast-2"
}

variable "github_repo" {
  type        = string
  description = "owner/name allowed to assume the CI roles."
}
