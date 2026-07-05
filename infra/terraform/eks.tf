# Community terraform-aws-modules/eks module - same rationale as the VPC module: hand-rolling
# an EKS control plane's IAM roles/policies and OIDC provider setup correctly is a lot of
# security-sensitive boilerplate that this module already gets right.
module "eks" {
  source  = "terraform-aws-modules/eks/aws"
  version = "~> 20.0"

  cluster_name    = local.name
  cluster_version = var.eks_cluster_version

  vpc_id     = module.vpc.vpc_id
  subnet_ids = module.vpc.private_subnets

  # Enables IAM Roles for Service Accounts (IRSA) - lets pods assume narrowly-scoped IAM roles
  # (e.g. document-service's S3 access) instead of using static AWS access keys in a K8s Secret.
  enable_irsa = true

  cluster_endpoint_public_access = true

  eks_managed_node_groups = {
    general = {
      instance_types = var.eks_node_instance_types
      min_size       = var.eks_node_min_size
      max_size       = var.eks_node_max_size
      desired_size   = var.eks_node_desired_size
    }
  }

  # Needed so the AWS Load Balancer Controller and cluster-autoscaler add-ons can be installed
  # via Helm right after cluster creation (both assumed to be installed out of band here -
  # see docs/deployment.md - to keep this module focused on the cluster itself).
  cluster_addons = {
    coredns                = { most_recent = true }
    kube-proxy              = { most_recent = true }
    vpc-cni                 = { most_recent = true }
    aws-ebs-csi-driver      = { most_recent = true }
  }
}

# IRSA role for document-service: scoped to only the one S3 bucket it needs, nothing else -
# the pod assumes this role via its Kubernetes ServiceAccount, no long-lived credentials ever
# touch a Secret. Wire the resulting `document_service_irsa_role_arn` output onto the
# document-service ServiceAccount annotation (eks.amazonaws.com/role-arn) in the Helm chart.
module "document_service_irsa" {
  source  = "terraform-aws-modules/iam/aws//modules/iam-role-for-service-accounts-eks"
  version = "~> 5.39"

  role_name = "${local.name}-document-service"

  oidc_providers = {
    main = {
      provider_arn               = module.eks.oidc_provider_arn
      namespace_service_accounts = ["smartclaim:document-service"]
    }
  }
}

resource "aws_iam_role_policy" "document_service_s3" {
  name = "${local.name}-document-service-s3"
  role = module.document_service_irsa.iam_role_name

  policy = jsonencode({
    Version = "2012-10-17"
    Statement = [
      {
        Effect   = "Allow"
        Action   = ["s3:GetObject", "s3:PutObject", "s3:DeleteObject"]
        Resource = "${module.documents_bucket.s3_bucket_arn}/*"
      },
      {
        Effect   = "Allow"
        Action   = ["s3:ListBucket"]
        Resource = module.documents_bucket.s3_bucket_arn
      }
    ]
  })
}
