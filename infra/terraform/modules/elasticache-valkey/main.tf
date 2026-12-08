resource "aws_elasticache_subnet_group" "this" {
  name       = "kovil-${var.env}-cache"
  subnet_ids = var.private_subnet_ids
}

# Ingress rules are added by the consuming service module (same pattern as rds-postgres).
resource "aws_security_group" "this" {
  name        = "kovil-${var.env}-cache"
  description = "Valkey; ingress rules are added by the consuming service module"
  vpc_id      = var.vpc_id
}

resource "aws_elasticache_replication_group" "this" {
  replication_group_id       = "kovil-${var.env}"
  description                = "kovil ${var.env} cache (single node, ADR-003)"
  engine                     = "valkey"
  engine_version             = var.engine_version
  node_type                  = var.node_type
  num_cache_clusters         = 1
  port                       = 6379
  automatic_failover_enabled = false
  multi_az_enabled           = false
  subnet_group_name          = aws_elasticache_subnet_group.this.name
  security_group_ids         = [aws_security_group.this.id]
  parameter_group_name       = "default.valkey8"
  at_rest_encryption_enabled = true
  transit_encryption_enabled = true
  snapshot_retention_limit   = var.snapshot_retention_days
  auto_minor_version_upgrade = true
}
