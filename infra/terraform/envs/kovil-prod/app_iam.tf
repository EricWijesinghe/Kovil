# Task-role grants: what the app may touch in AWS. Toss, SOLAPI, juso, Expo and Turnstile use their own keys.
data "aws_iam_policy_document" "media_rw" {
  statement {
    actions   = ["s3:GetObject", "s3:PutObject", "s3:DeleteObject", "s3:AbortMultipartUpload"]
    resources = ["${module.media.bucket_arn}/*"]
  }
  statement {
    actions   = ["s3:ListBucket"]
    resources = [module.media.bucket_arn]
  }
  statement {
    actions   = ["kms:Decrypt", "kms:Encrypt", "kms:GenerateDataKey"]
    resources = [module.media.kms_key_arn]
  }
}

data "aws_iam_policy_document" "queues" {
  statement {
    actions   = ["sqs:SendMessage", "sqs:ReceiveMessage", "sqs:DeleteMessage", "sqs:ChangeMessageVisibility", "sqs:GetQueueAttributes", "sqs:GetQueueUrl"]
    resources = [module.notify_events.queue_arn, module.seller_events.queue_arn]
  }
  statement {
    actions   = ["kms:Decrypt", "kms:GenerateDataKey"]
    resources = [module.notify_events.kms_key_arn, module.seller_events.kms_key_arn]
  }
}

data "aws_iam_policy_document" "api_task" {
  source_policy_documents = [data.aws_iam_policy_document.media_rw.json, data.aws_iam_policy_document.queues.json]
}

data "aws_iam_policy_document" "worker_task" {
  source_policy_documents = [data.aws_iam_policy_document.media_rw.json, data.aws_iam_policy_document.queues.json]
}
