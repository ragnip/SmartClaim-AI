# Replaces the self-hosted kafka+zookeeper pods (infra/k8s/base/kafka.yaml,
# infra/k8s/base/zookeeper.yaml) - MSK manages Zookeeper/KRaft internally, so nothing in the
# app config changes except KAFKA_BROKER pointing at the bootstrap brokers below.
resource "aws_security_group" "msk" {
  name_prefix = "${local.name}-msk-"
  vpc_id      = module.vpc.vpc_id

  ingress {
    description     = "Kafka (plaintext, in-VPC only) from the EKS node group"
    from_port       = 9092
    to_port         = 9092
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

resource "aws_msk_cluster" "this" {
  cluster_name           = "${local.name}-kafka"
  kafka_version          = var.msk_kafka_version
  number_of_broker_nodes = var.msk_broker_count

  broker_node_group_info {
    instance_type   = var.msk_broker_instance_type
    client_subnets  = module.vpc.private_subnets
    security_groups = [aws_security_group.msk.id]

    storage_info {
      ebs_storage_info {
        volume_size = 100
      }
    }
  }

  encryption_info {
    encryption_in_transit {
      client_broker = "TLS_PLAINTEXT" # matches the app's current plaintext KAFKA_BROKER config
      in_cluster    = true
    }
  }
}
