terraform {
  required_version = ">= 1.7"

  required_providers {
    aws = {
      source  = "hashicorp/aws"
      version = "~> 5.0"
    }
  }

  # Not committed as a real backend - a portfolio/demo project shouldn't assume a specific
  # S3 bucket + DynamoDB lock table exist. Real usage supplies this via
  # `terraform init -backend-config=backend-prod.hcl` (see the CD workflow), pointing at a
  # bucket/table provisioned once, out of band, before this module is ever applied.
  backend "s3" {}
}
