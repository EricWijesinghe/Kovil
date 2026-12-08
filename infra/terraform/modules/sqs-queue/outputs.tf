output "queue_url" {
  value = aws_sqs_queue.this.url
}

output "queue_arn" {
  value = aws_sqs_queue.this.arn
}

output "dead_letter_queue_arn" {
  value = aws_sqs_queue.dead_letter.arn
}

output "kms_key_arn" {
  value = aws_kms_key.this.arn
}

output "queue_name" {
  value = aws_sqs_queue.this.name
}
