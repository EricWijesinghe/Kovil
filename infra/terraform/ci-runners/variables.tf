variable "region" {
  type    = string
  default = "ap-northeast-2"
}

variable "aws_account_id" {
  type    = string
  default = "007303174696"
}

variable "vpc_cidr" {
  type    = string
  default = "10.60.0.0/16"
}

variable "github_repo" {
  type    = string
  default = "EricWijesinghe/Kovil"
}

# Off until the GitHub App exists. Set true with the app values below to create runners.
variable "enable_runners" {
  type    = bool
  default = false
}

variable "github_app_id" {
  type    = string
  default = null
}

# Base64 of the App .pem. Pass via TF_VAR_github_app_key_base64, never commit.
variable "github_app_key_base64" {
  type      = string
  default   = null
  sensitive = true
}

# Webhook secret set on the App. Pass via TF_VAR_github_app_webhook_secret, never commit.
variable "github_app_webhook_secret" {
  type      = string
  default   = null
  sensitive = true
}

variable "runners_maximum_count" {
  type    = number
  default = 10
}

variable "instance_types" {
  type    = list(string)
  default = ["m7i.xlarge", "m6i.xlarge", "m5.xlarge", "c6i.xlarge"]
}
