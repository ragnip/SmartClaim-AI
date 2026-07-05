# Deployment: Kubernetes, Helm, CI/CD, and AWS

Two parallel ways to run this on Kubernetes - pick one, they're not meant to be used together:

- **Kustomize** (`infra/k8s/`) - plain manifests, base + dev/staging/prod overlays.
- **Helm** (`infra/helm/smartclaim/`) - one chart, values-driven, the one the CD pipeline
  (`.github/workflows/cd.yml`) actually deploys with.

Both describe the same architecture. Showing both is deliberate for a portfolio project - they're
different tools for the same job, and the tradeoffs are worth knowing (see below) - but a real
project would pick one, not maintain both indefinitely.

**Honesty check before any of this**: none of infra/k8s, infra/helm, .github/workflows/cd.yml,
or infra/terraform has been run against a real cluster or AWS account in this project's
history. There is no AWS account, no EKS cluster, no GHCR credentials. Every artifact here was
built and then validated as far as this environment allows:
- `kubectl kustomize` rendered every overlay cleanly (dev, staging, prod) and prod's deletion
  of the self-hosted infra + HPA + ALB ingress were confirmed present/absent by inspecting the
  rendered output, not just assumed.
- `helm lint` and `helm template` (default values and `values-prod.yaml`) both render cleanly,
  including the IRSA ServiceAccount wiring.
- `.github/workflows/cd.yml` was checked for valid YAML syntax with a Python script, not run.
- `infra/terraform` could not be `terraform init`'d in this environment - every attempt to
  download provider plugins from `registry.terraform.io`/`releases.hashicorp.com` failed with a
  connection-reset network error, the same class of failure seen pulling Docker images in
  Phase 9. Reviewed manually instead, and that review caught a real bug (see below) before it
  ever would have surfaced in a real `terraform plan`.

## Kubernetes (Kustomize)

```
infra/k8s/
├── base/              # namespace, ConfigMap, Secret template, every Deployment+Service,
│                      # self-hosted postgres/redis/kafka/zookeeper/minio, Ingress
└── overlays/
    ├── dev/           # replicas=1 everywhere, images resolved from local `docker compose build`
    ├── staging/       # base replica counts, images from a real registry
    └── prod/          # deletes the self-hosted infra Deployments/Services/PVCs entirely,
                       # patches the ConfigMap to AWS endpoints, adds HPAs for api-gateway +
                       # claim-service, switches the Ingress to ALB annotations
```

Render and inspect before applying anywhere:
```powershell
kubectl kustomize infra/k8s/overlays/dev    # or staging / prod
```

A real bug caught while building this: the dev overlay's replica-count patch used a
`labelSelector` JSON6902 patch target, which silently matched nothing - these Deployments only
carry an `app` label on the pod template/selector, not on the Deployment's own top-level
`metadata.labels`, which is what `labelSelector` patches actually look at. Switched to
Kustomize's purpose-built `replicas:` field (targets by resource name, no label matching
involved) and confirmed via the rendered output that every service actually dropped to 1.

## Helm

```
infra/helm/smartclaim/
├── Chart.yaml
├── values.yaml         # dev defaults: self-hosted infra enabled, images resolve to
│                       # docker-compose's local tags
├── values-prod.yaml    # AWS override profile: infra disabled, ALB ingress, autoscaling on,
│                       # placeholder endpoints meant to be replaced by --set at deploy time
├── files/
│   └── init-databases.sh
└── templates/
    ├── _helpers.tpl          # smartclaim.labels, smartclaim.image
    ├── services.yaml         # ONE template, `range`s over values.yaml's `services:` map to
    │                         # generate a Deployment+Service per entry - add a service by
    │                         # adding a values.yaml entry, not a new template file
    ├── serviceaccount.yaml   # only rendered when documentServiceIrsaRoleArn is set
    ├── postgres.yaml / redis.yaml / kafka.yaml / minio.yaml   # each gated on
    │                         # infrastructure.<name>.enabled
    ├── configmap.yaml / secret.yaml / ingress.yaml / hpa.yaml / namespace.yaml
```

```powershell
helm lint infra/helm/smartclaim
helm template smartclaim infra/helm/smartclaim                                    # dev
helm template smartclaim infra/helm/smartclaim -f infra/helm/smartclaim/values-prod.yaml  # prod
```

**Kustomize vs. Helm, honestly**: Kustomize's patch-based model is easier to read diff-by-diff
(you see exactly what changes per environment) but has no templating - adding a service means
copy-pasting a whole Deployment+Service block. Helm's `range`-over-`values.yaml` template is the
opposite tradeoff: adding a service is a five-line values.yaml entry, but you have to trust the
template logic to render correctly rather than reading the final YAML directly in the repo. For
a project this size (10 near-identical services), Helm's DRY-ness is the better default; for a
project with 2-3 services that all need genuinely different logic, Kustomize's directness
usually wins. This repo shows both because a portfolio benefits from demonstrating the
tradeoff; pick one for a real project.

### A real gap this exercise caught: IRSA needs a ServiceAccount, and nothing created one

`infra/terraform/eks.tf` provisions an IAM role for document-service scoped to exactly the one
S3 bucket it needs (IRSA - IAM Roles for Service Accounts), trusting the EKS OIDC provider for
`namespace_service_accounts = ["smartclaim:document-service"]`. That only works if a Kubernetes
ServiceAccount literally named `document-service` exists in the `smartclaim` namespace *and*
document-service's pod actually uses it (`spec.template.spec.serviceAccountName`). Neither
existed - the Helm chart had no ServiceAccount template at all, so every pod ran under the
namespace's `default` ServiceAccount, and the Terraform-provisioned IAM role would have had
nothing to attach to. Fixed: `templates/serviceaccount.yaml` (rendered only when
`documentServiceIrsaRoleArn` is set - locally, document-service just uses static MinIO keys
instead) and `templates/services.yaml` now emits `serviceAccountName` when a service's values
entry sets one. Confirmed via `helm template ... -f values-prod.yaml` that the rendered
Deployment actually references the ServiceAccount, not just that the ServiceAccount object
exists in isolation.

## CI/CD (`.github/workflows/cd.yml`)

Triggered on pushing a `v*` tag:
1. **build-and-push** - a matrix job builds and pushes all 10 images (9 Spring services +
   frontend) to GHCR, tagged with both the git SHA and `latest`.
2. **deploy-production** - gated behind a GitHub Environment (`production`) requiring manual
   approval; assumes an AWS IAM role via OIDC federation (no static AWS keys in secrets),
   updates the local kubeconfig for the target EKS cluster, reads live infrastructure endpoints
   out of Terraform state (`terraform output`), and runs `helm upgrade --install` with those
   endpoints injected via `--set`.

Real secret values (DB password, JWT secret, LLM API keys) are never passed through this
pipeline directly - the intended real-world setup is the External Secrets Operator syncing them
into the cluster from AWS Secrets Manager, so they never transit a CI log or a `--set` flag.

## AWS (Terraform, `infra/terraform/`)

One Terraform root module, built on the community `terraform-aws-modules` ecosystem (VPC, EKS,
IAM-for-IRSA, RDS-Aurora, S3) rather than hand-rolled resources - correctly wiring an EKS
cluster's IAM trust policies and an OIDC provider from scratch is a well-solved problem with a
lot of security-sensitive detail; reusing the widely-audited community modules is what a
competent engineer actually does, not a shortcut.

| Resource | Replaces (in K8s manifests) | Notes |
|---|---|---|
| VPC (3 AZs, public/private/database subnet tiers) | - | Kubernetes/ALB auto-discovery tags on public/private subnets |
| EKS cluster + managed node group | - | IRSA enabled |
| Aurora PostgreSQL Serverless v2 (one cluster, six databases) | self-hosted `postgres` | Matches schema-per-service (docs/db-schema.md) without six separate RDS instances |
| ElastiCache Redis replication group | self-hosted `redis` | Multi-AZ + automatic failover only in prod |
| MSK (Kafka) | self-hosted `kafka` + `zookeeper` | MSK manages consensus internally, no separate Zookeeper to run |
| S3 bucket (versioned, encrypted, public access blocked) | self-hosted `minio` | document-service's code is unchanged - same S3 API either way |
| IRSA role for document-service | static `S3_ACCESS_KEY`/`S3_SECRET_KEY` | Scoped to only this one bucket, no long-lived credentials |

Outputs (`aurora_endpoint`, `elasticache_endpoint`, `msk_bootstrap_brokers`, `s3_bucket_name`,
`document_service_irsa_role_arn`) are exactly what `cd.yml` reads and feeds into `helm upgrade
--set`, so nothing about the real endpoints is ever hardcoded into a committed file.

**A bug this review caught**: `rds.tf` referenced `module.vpc.database_subnet_group_name`, but
the original `vpc.tf` never actually requested database subnets from the VPC module (only
`private_subnets`/`public_subnets`), so that reference would have resolved to nothing. Fixed by
adding a third subnet tier (`database_subnets`, `create_database_subnet_group = true`) with
non-overlapping CIDR ranges. Caught by re-reading the cross-file reference carefully, since
`terraform validate` wasn't available to catch it automatically here.

**Known simplification**: the `aws-ebs-csi-driver` cluster addon is enabled via
`cluster_addons` without a dedicated IRSA role wired to it. In a fully hardened setup that
addon needs its own IAM role (AWS's own EKS best-practices guide covers this) - omitted here to
keep the module focused on the application's own resources rather than every general EKS
add-on's IAM specifics.
