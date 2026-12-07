variable "env" {
  type        = string
  description = "Environment name (dev, stg, uat, prod, shared)."
}

variable "vpc_cidr" {
  type        = string
  description = "VPC CIDR; /16 recommended (carved into /20 subnets)."
}

variable "single_nat_gateway" {
  type        = bool
  default     = true
  description = "One NAT gateway shared by both AZs (nonprod). False = one per AZ (prod, ADR-020)."
}
