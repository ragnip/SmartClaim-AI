# One Aurora PostgreSQL Serverless v2 cluster hosting all six schema-per-service databases
# (see local.databases) - cheaper and simpler to operate than six separate RDS instances,
# while each service still only ever connects to its own database (enforced at the
# application config level, see config-repo/*.yml's per-service JDBC URLs).
module "aurora_postgresql" {
  source  = "terraform-aws-modules/rds-aurora/aws"
  version = "~> 9.10"

  name           = "${local.name}-aurora"
  engine         = "aurora-postgresql"
  engine_mode    = "provisioned"
  engine_version = "16.4"

  master_username = var.aurora_master_username
  manage_master_user_password = true # Terraform provisions + rotates via AWS Secrets Manager

  vpc_id                 = module.vpc.vpc_id
  db_subnet_group_name    = module.vpc.database_subnet_group_name
  create_db_subnet_group  = false
  vpc_security_group_ids  = [aws_security_group.aurora.id]

  serverlessv2_scaling_configuration = {
    min_capacity = var.aurora_min_capacity
    max_capacity = var.aurora_max_capacity
  }

  instance_class = "db.serverless"
  instances = {
    writer = {}
  }

  storage_encrypted   = true
  apply_immediately   = var.environment != "prod"
  skip_final_snapshot = var.environment != "prod"
}

resource "aws_security_group" "aurora" {
  name_prefix = "${local.name}-aurora-"
  vpc_id      = module.vpc.vpc_id

  ingress {
    description     = "Postgres from the EKS node group only"
    from_port       = 5432
    to_port         = 5432
    protocol        = "tcp"
    security_groups = [module.eks.node_security_group_id]
  }

  egress {
    from_port   = 0
    to_port     = 0
    protocol    = "-1"
    cidr_blocks = ["0.0.0.0/0"]
  }
}

# Runs once against the new cluster to create the six per-service databases (analogous to
# infra/docker/postgres-init/init-databases.sh, but via Terraform's postgresql provider isn't
# used here to avoid a second provider dependency - documented as a one-time manual/CD step:
#   for db in userdb claimdb documentdb aidb notificationdb auditdb; do
#     psql "$AURORA_ADMIN_CONN_STRING" -c "CREATE DATABASE $db;"
#   done
