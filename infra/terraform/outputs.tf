# Consumed by .github/workflows/cd.yml's `terraform output` step to wire live endpoints into
# `helm upgrade --set config.xxx=...` at deploy time - these are never hardcoded into any
# committed Helm values file (see values-prod.yaml's header comment).

output "eks_cluster_name" {
  value = module.eks.cluster_name
}

output "vpc_id" {
  value = module.vpc.vpc_id
}

output "aurora_endpoint" {
  description = "Aurora Serverless v2 writer endpoint - used as POSTGRES_HOST"
  value       = module.aurora_postgresql.cluster_endpoint
}

output "aurora_master_user_secret_arn" {
  description = "AWS Secrets Manager ARN holding the Terraform-managed master password"
  value       = module.aurora_postgresql.cluster_master_user_secret
  sensitive   = true
}

output "elasticache_endpoint" {
  description = "Redis primary endpoint - used as REDIS_HOST"
  value       = aws_elasticache_replication_group.redis.primary_endpoint_address
}

output "msk_bootstrap_brokers" {
  description = "Kafka bootstrap brokers (plaintext) - used as KAFKA_BROKER"
  value       = aws_msk_cluster.this.bootstrap_brokers
}

output "s3_bucket_name" {
  description = "Document storage bucket - used as S3_BUCKET"
  value       = module.documents_bucket.s3_bucket_id
}

output "document_service_irsa_role_arn" {
  description = "IAM role ARN for document-service's ServiceAccount annotation (eks.amazonaws.com/role-arn)"
  value       = module.document_service_irsa.iam_role_arn
}
