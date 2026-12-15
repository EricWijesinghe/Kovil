locals {
  kms_key_arn = var.kms_key_arn != null ? var.kms_key_arn : one(aws_kms_key.this[*].arn)
}

resource "aws_kms_key" "this" {
  count                   = var.kms_key_arn == null ? 1 : 0
  description             = "kovil-${var.env}-sqs-${var.name}"
  enable_key_rotation     = true
  deletion_window_in_days = 30
}

resource "aws_sqs_queue" "dead_letter" {
  name                      = "kovil-${var.env}-${var.name}-dlq"
  kms_master_key_id         = local.kms_key_arn
  message_retention_seconds = 1209600
}

resource "aws_sqs_queue" "this" {
  name                       = "kovil-${var.env}-${var.name}"
  kms_master_key_id          = local.kms_key_arn
  visibility_timeout_seconds = var.visibility_timeout_seconds
  message_retention_seconds  = 345600
  redrive_policy = jsonencode({
    deadLetterTargetArn = aws_sqs_queue.dead_letter.arn
    maxReceiveCount     = var.max_receive_count
  })
}

# Keeps state of stacks created before the key became optional.
moved {
  from = aws_kms_key.this
  to   = aws_kms_key.this[0]
}
