variable "aws_region" {
  description = "AWS region to deploy into"
  type        = string
  default     = "us-east-1"
}

variable "project_name" {
  description = "Prefix applied to every resource name/tag"
  type        = string
  default     = "smartclaim"
}

variable "environment" {
  description = "Deployment environment (dev/staging/prod) - tagged onto every resource"
  type        = string
  default     = "prod"
}

variable "vpc_cidr" {
  description = "CIDR block for the VPC"
  type        = string
  default     = "10.0.0.0/16"
}

variable "eks_cluster_version" {
  description = "Kubernetes version for the EKS control plane"
  type        = string
  default     = "1.30"
}

variable "eks_node_instance_types" {
  description = "Instance types for the general-purpose EKS managed node group"
  type        = list(string)
  default     = ["m6i.large"]
}

variable "eks_node_min_size" {
  type    = number
  default = 3
}

variable "eks_node_max_size" {
  type    = number
  default = 10
}

variable "eks_node_desired_size" {
  type    = number
  default = 3
}

variable "aurora_min_capacity" {
  description = "Aurora Serverless v2 minimum ACUs"
  type        = number
  default     = 0.5
}

variable "aurora_max_capacity" {
  description = "Aurora Serverless v2 maximum ACUs"
  type        = number
  default     = 4
}

variable "aurora_master_username" {
  type    = string
  default = "smartclaim"
}

variable "elasticache_node_type" {
  type    = string
  default = "cache.t4g.small"
}

variable "msk_kafka_version" {
  type    = string
  default = "3.7.x"
}

variable "msk_broker_instance_type" {
  type    = string
  default = "kafka.t3.small"
}

variable "msk_broker_count" {
  description = "Must be a multiple of the number of AZs used (3 here)"
  type        = number
  default     = 3
}
