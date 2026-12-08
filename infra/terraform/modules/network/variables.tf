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

variable "enable_nat" {
  type        = bool
  default     = true
  description = "False = no NAT gateway at all (prod launch, docs/DEPLOY.md). Tasks then need public subnets and public IPs."
}
