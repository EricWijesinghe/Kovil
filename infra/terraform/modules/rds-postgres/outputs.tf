output "identifier" {
  value = aws_db_instance.this.identifier
}

output "endpoint" {
  value = aws_db_instance.this.endpoint
}

output "address" {
  value = aws_db_instance.this.address
}

output "port" {
  value = aws_db_instance.this.port
}

output "master_user_secret_arn" {
  value = aws_db_instance.this.master_user_secret[0].secret_arn
}

output "kms_key_arn" {
  value = local.kms_key_arn
}

output "security_group_id" {
  value = aws_security_group.db.id
}

output "arn" {
  value = aws_db_instance.this.arn
}

output "replica_addresses" {
  value = aws_db_instance.replica[*].address
}
