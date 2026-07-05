# Uses the community terraform-aws-modules/vpc module rather than hand-rolled subnet/route-table
# resources - VPC networking math (CIDR splitting, NAT placement, route tables per AZ) is a
# well-solved problem; reimplementing it from scratch would only add risk for no benefit.
module "vpc" {
  source  = "terraform-aws-modules/vpc/aws"
  version = "~> 5.8"

  name = local.name
  cidr = var.vpc_cidr
  azs  = local.azs

  # /20 per AZ leaves room to grow. Three tiers, non-overlapping /20 blocks carved out of the
  # /16 (0-2 private, 8-10 public, 16-18 database - up to 16 such blocks fit in a /16, so this
  # leaves plenty of headroom): private subnets host EKS nodes, public subnets host only the
  # ALB/NAT gateways, and database subnets (their own tier, no route to the internet at all)
  # host Aurora - referenced below via create_database_subnet_group.
  private_subnets  = [for i, az in local.azs : cidrsubnet(var.vpc_cidr, 4, i)]
  public_subnets   = [for i, az in local.azs : cidrsubnet(var.vpc_cidr, 4, i + 8)]
  database_subnets = [for i, az in local.azs : cidrsubnet(var.vpc_cidr, 4, i + 16)]

  create_database_subnet_group = true

  enable_nat_gateway   = true
  single_nat_gateway   = var.environment != "prod" # one shared NAT outside prod to cut cost
  enable_dns_hostnames = true

  # Required tags for the EKS + AWS Load Balancer Controller to auto-discover these subnets.
  public_subnet_tags = {
    "kubernetes.io/role/elb"                     = "1"
    "kubernetes.io/cluster/${local.name}"        = "shared"
  }
  private_subnet_tags = {
    "kubernetes.io/role/internal-elb"             = "1"
    "kubernetes.io/cluster/${local.name}"         = "shared"
  }
}
