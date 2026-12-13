locals {
  kms_key_arn = var.kms_key_arn != null ? var.kms_key_arn : one(aws_kms_key.this[*].arn)
}

resource "aws_kms_key" "this" {
  count                   = var.kms_key_arn == null ? 1 : 0
  description             = "kovil-${var.env}-postgres"
  enable_key_rotation     = true
  deletion_window_in_days = 30
}

resource "aws_db_subnet_group" "this" {
  name       = "kovil-${var.env}"
  subnet_ids = var.private_subnet_ids
}

resource "aws_security_group" "db" {
  name        = "kovil-${var.env}-db"
  description = "PostgreSQL; ingress rules are added by the consuming service module"
  vpc_id      = var.vpc_id
}

resource "aws_db_parameter_group" "this" {
  name   = "kovil-${var.env}-pg17"
  family = "postgres17"
  parameter {
    name  = "rds.force_ssl"
    value = "1"
  }
  # docs/04-platform.md 12.5
  parameter {
    name  = "log_min_duration_statement"
    value = "500"
  }
  parameter {
    name  = "idle_in_transaction_session_timeout"
    value = "30000"
  }
}

resource "aws_db_instance" "this" {
  identifier                      = "kovil-${var.env}"
  engine                          = "postgres"
  engine_version                  = "17"
  instance_class                  = var.instance_class
  allocated_storage               = var.allocated_storage_gb
  max_allocated_storage           = var.max_allocated_storage_gb
  storage_type                    = "gp3"
  storage_encrypted               = true
  kms_key_id                      = local.kms_key_arn
  db_name                         = "kovil"
  username                        = "kovil"
  manage_master_user_password     = true
  master_user_secret_kms_key_id   = local.kms_key_arn
  db_subnet_group_name            = aws_db_subnet_group.this.name
  vpc_security_group_ids          = [aws_security_group.db.id]
  parameter_group_name            = aws_db_parameter_group.this.name
  multi_az                        = var.multi_az
  publicly_accessible             = false
  backup_retention_period         = var.backup_retention_days
  deletion_protection             = var.deletion_protection
  skip_final_snapshot             = false
  final_snapshot_identifier       = "kovil-${var.env}-final"
  auto_minor_version_upgrade      = true
  copy_tags_to_snapshot           = true
  performance_insights_enabled    = true
  performance_insights_kms_key_id = local.kms_key_arn
}

# Off by default (count 0). Enabling it needs the app side too: KOVIL_DB_REPLICA_ENABLED=true and
# KOVIL_DB_REPLICA_URL set to replica_addresses[0] (backend shared/db).
resource "aws_db_instance" "replica" {
  count                           = var.read_replica_count
  identifier                      = "kovil-${var.env}-replica-${count.index + 1}"
  replicate_source_db             = aws_db_instance.this.identifier
  instance_class                  = coalesce(var.read_replica_instance_class, var.instance_class)
  storage_encrypted               = true
  kms_key_id                      = local.kms_key_arn
  db_subnet_group_name            = aws_db_subnet_group.this.name
  vpc_security_group_ids          = [aws_security_group.db.id]
  parameter_group_name            = aws_db_parameter_group.this.name
  publicly_accessible             = false
  deletion_protection             = var.deletion_protection
  skip_final_snapshot             = true
  auto_minor_version_upgrade      = true
  copy_tags_to_snapshot           = true
  performance_insights_enabled    = true
  performance_insights_kms_key_id = local.kms_key_arn
}

# Keeps state of stacks created before the key became optional.
moved {
  from = aws_kms_key.this
  to   = aws_kms_key.this[0]
}
