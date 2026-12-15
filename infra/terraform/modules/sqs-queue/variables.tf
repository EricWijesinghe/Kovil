variable "env" {
  type        = string
  description = "Environment name; part of the queue name."
}

variable "name" {
  type        = string
  description = "Queue purpose, e.g. events."
}

variable "visibility_timeout_seconds" {
  type    = number
  default = 60
}

variable "max_receive_count" {
  type        = number
  default     = 5
  description = "Receives before a message moves to the dead-letter queue."
}

variable "kms_key_arn" {
  type        = string
  default     = null
  description = "Existing CMK to encrypt with (one shared key per stack saves $1-3/month per key). Null = create a dedicated key."
}
