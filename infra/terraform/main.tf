provider "aws" {
  region = var.aws_region

  default_tags {
    tags = {
      Project     = var.project_name
      Environment = var.environment
      ManagedBy   = "terraform"
    }
  }
}

data "aws_availability_zones" "available" {
  state = "available"
}

locals {
  name = "${var.project_name}-${var.environment}"
  azs  = slice(data.aws_availability_zones.available.names, 0, 3)

  # Schema-per-service (docs/db-schema.md) maps to one Aurora cluster hosting six databases,
  # rather than six separate RDS instances - cheaper and simpler to operate while keeping the
  # same per-service ownership at the schema/database level.
  databases = ["userdb", "claimdb", "documentdb", "aidb", "notificationdb", "auditdb"]
}
