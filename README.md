# SmartClaim AI Platform

<!-- Replace OWNER once this is pushed to your own GitHub account/org. -->
[![CI](https://github.com/OWNER/smartclaim-ai-platform/actions/workflows/ci.yml/badge.svg)](https://github.com/OWNER/smartclaim-ai-platform/actions/workflows/ci.yml)
[![License: MIT](https://img.shields.io/badge/License-MIT-blue.svg)](LICENSE)

AI-powered insurance claims processing platform built as a Java/Spring Boot
microservices system: customers submit claims and documents, an AI review
service summarizes claims and scores fraud risk, and claims analysts/managers
work the queue through role-based dashboards.

Built as a full-stack portfolio project demonstrating Spring Boot 3,
microservices, Kafka, PostgreSQL, Redis, Docker/Kubernetes, CI/CD, Next.js,
and LLM API integration.

**Contents:** [Screenshots](#screenshots) - [Documentation](#documentation) -
[Services](#services) - [Build roadmap](#build-roadmap) - [Prerequisites](#prerequisites) -
[Local setup](#local-setup) - [Testing](#testing) - [Repository layout](#repository-layout) -
[Interview talking points](#interview-talking-points)

## Screenshots

<table>
<tr>
<td><img src="docs/screenshots/login.png" alt="Login page" width="400"/></td>
<td><img src="docs/screenshots/register.png" alt="Register page" width="400"/></td>
</tr>
<tr>
<td align="center"><em>Login</em></td>
<td align="center"><em>Register</em></td>
</tr>
</table>

These two were captured with Playwright against a live `next dev` server - they don't need the
backend. The four role-based dashboards (Customer/Analyst/Manager/Admin) do need the full stack
running with real data (`docker compose up`, then register a few accounts and submit some
claims); add screenshots of those to `docs/screenshots/` once you've done that locally, since
capturing them requires state (logged-in sessions, seeded claims) this repo doesn't ship with.

## Documentation

- [Architecture](docs/architecture.md)
- [Database schema](docs/db-schema.md)
- [Kafka event flow](docs/kafka-events.md)
- [AI review workflow](docs/ai-workflow.md)
- [API list](docs/api-list.md)
- [Testing strategy](docs/testing.md)
- [Deployment: Kubernetes, Helm, CI/CD, AWS](docs/deployment.md)
- [Resume bullets](docs/resume-bullets.md) (for the person who built this, not the reviewer)

## Services

| Service | Port | Responsibility |
|---|---|---|
| api-gateway | 8080 | Single entry point, JWT validation, routing |
| user-service | 8081 | Registration, login, JWT issuance, RBAC |
| claim-service | 8082 | Claim submission/search/status, assignment, risk scoring, Redis-cached dashboards |
| document-service | 8083 | Document/image upload to S3 (MinIO locally), metadata in Postgres |
| ai-review-service | 8084 | LLM-backed (or mock) claim summarization, severity, fraud scoring |
| notification-service | 8085 | Consumes claim events, sends + records notifications |
| audit-service | 8086 | Immutable audit trail of every domain event |
| config-server | 8888 | Centralized config (Spring Cloud Config, native profile) |
| discovery-server | 8761 | Eureka registry (local/docker-compose only; EKS uses native K8s DNS) |
| frontend | 3000 | Next.js dashboards (Customer/Analyst/Manager/Admin) |

## Build roadmap

- [x] **Phase 1** - Architecture, repo structure, database schema, API design
- [x] **Phase 2** - Spring Boot microservices setup (this scaffold: parent POM, config/discovery/gateway, bootable service skeletons, JWT wiring, Docker Compose, CI)
- [x] **Phase 3** - PostgreSQL entities, repositories, services, REST APIs (Flyway migrations enabled, full reactor builds clean)
- [x] **Phase 4** - Kafka event-driven workflows (producers/consumers wired for the full claim lifecycle; ai-review-service's consumer is a logging stub pending Phase 5)
- [x] **Phase 5** - AI review service integration (mock/Anthropic/OpenAI behind one interface, schema validation, confidence threshold + rule fallback, cross-service context fetching)
- [x] **Phase 6** - Redis caching (claim-status lookups + manager dashboard summary, both in claim-service)
- [x] **Phase 7** - Next.js frontend dashboards (Customer, Claims Analyst, Manager, Admin - JWT auth, role-based routing, full claim lifecycle UI)
- [x] **Phase 8** - Docker Compose local setup (validated: `docker compose config` clean, frontend image builds end to end)
- [x] **Phase 9** - Unit (JUnit5/Mockito), integration (Testcontainers), and E2E (Playwright) testing - see [docs/testing.md](docs/testing.md)
- [x] **Phase 10** - Kubernetes (Kustomize base + dev/staging/prod overlays), Helm chart, GitHub Actions CD, AWS Terraform (VPC/EKS/Aurora/ElastiCache/MSK/S3/IRSA) - see [docs/deployment.md](docs/deployment.md)
- [x] **Phase 11** - README polish, Mermaid architecture/ER/sequence diagrams, real screenshots, [resume bullets](docs/resume-bullets.md)

## Prerequisites

- Java 17, Maven 3.9+
- Docker Desktop
- Node 20+ (frontend)

## Local setup

```powershell
cd smartclaim-ai-platform
Copy-Item .env.example .env   # fill in optional LLM API key; everything else has safe dev defaults

# Build the whole multi-module reactor
mvn -q -DskipTests package

# Run everything (Postgres, Redis, Kafka, MinIO, config/discovery/gateway, all 6 services, frontend, Prometheus, Grafana)
docker compose up --build
```

Once up:
- Frontend: http://localhost:3000
- API Gateway: http://localhost:8080
- Eureka dashboard: http://localhost:8761
- Config Server: http://localhost:8888
- MinIO console: http://localhost:9001
- Prometheus: http://localhost:9090
- Grafana: http://localhost:3001

### Running a single service locally (outside Docker)

```powershell
docker compose up postgres redis kafka minio config-server discovery-server -d
cd services/claim-service
..\..\mvnw spring-boot:run
```

### Running the frontend locally (outside Docker)

```powershell
cd frontend
Copy-Item .env.local.example .env.local
npm install
npm run dev
```

## Testing

```powershell
# Backend: unit tests + the Testcontainers integration test (needs Docker Desktop running)
mvn test

# Frontend: type check + lint + production build
cd frontend; npm run typecheck; npm run build

# Frontend: end-to-end tests (needs the real stack running - see docs/testing.md)
cd frontend; npm run test:e2e
```

See [docs/testing.md](docs/testing.md) for what each layer actually covers and why.

## Repository layout

```
smartclaim-ai-platform/
├── api-gateway/          Spring Cloud Gateway - routing + edge JWT validation
├── config-server/         Spring Cloud Config - serves config-repo/*.yml to every service
├── discovery-server/      Eureka registry
├── libs/
│   ├── common-events/     Shared Kafka event payload records + topic name constants
│   ├── common-security/   JWT issue/validate, Role enum, servlet auth filter
│   └── common-web/        ApiResponse envelope, GlobalExceptionHandler
├── services/
│   ├── user-service/
│   ├── claim-service/
│   ├── document-service/
│   ├── ai-review-service/
│   ├── notification-service/
│   └── audit-service/
├── frontend/              Next.js dashboards - App Router, TypeScript, Tailwind
│   └── src/
│       ├── app/           customer/, analyst/, manager/, admin/ route groups + login/register
│       ├── components/    shared UI + claims/ subcomponents (info card, timeline, AI review card...)
│       └── lib/           api client, JWT auth context, TS types mirroring backend DTOs
├── infra/
│   ├── docker/            Postgres multi-database init script
│   ├── prometheus/        Scrape config for every service's /actuator/prometheus
│   ├── grafana/           Provisioned datasource + the smartclaim-overview dashboard JSON
│   ├── k8s/               Kustomize base + dev/staging/prod overlays
│   ├── helm/              Helm chart (values-driven, DRY service templates)
│   └── terraform/         AWS: VPC, EKS, Aurora, ElastiCache, MSK, S3, IRSA
├── docs/                  architecture.md, db-schema.md, kafka-events.md, ai-workflow.md,
│                          api-list.md, testing.md, deployment.md
├── .github/workflows/     ci.yml (build+test), cd.yml (build/push images, deploy via Helm)
└── docker-compose.yml
```

## Interview talking points

Roughly in the order these decisions came up while building this, phase by phase:

- **Why does the API gateway not reuse the `common-security`/`common-web`
  libraries the other six services share?** Those libraries pull in
  `spring-boot-starter-web` (the servlet stack), which conflicts with the
  reactive WebFlux stack Spring Cloud Gateway needs - a real classpath
  conflict worth knowing about before it costs you a debugging afternoon.
- **Why schema-per-service instead of one shared database?** Each service owns
  its data and migrations independently (see `docs/db-schema.md`); this is
  what lets teams deploy services on separate schedules without coordinating
  a shared migration.
- **Why is `claim.validated` a separate event from `ai.review.requested`?**
  It decouples a data-completeness fact (all required docs are in) from a
  business action (kick off AI analysis), so an analyst can manually
  re-trigger review later without needing to re-validate documents.
- **How does the AI service stay safe against untrusted LLM output?** Every
  response is checked against a JSON schema and a confidence threshold before
  it's persisted or acted on; below-threshold responses fall back to
  rule-based `review_rules` instead of being trusted outright. A provider call
  that errors out is treated identically to a validation failure - both route
  to an honest "manual review" result rather than leaving the claim stuck.
- **Why doesn't the LLM decide which documents are missing?** Because
  claim-service already knows that deterministically (a set difference against
  its own required-documents list) - asking an LLM to redo a purely mechanical
  comparison would only add a chance of getting it wrong. `AiReviewOrchestrator`
  computes `missingDocuments` itself and only asks the AI for things that
  genuinely need language understanding (summary, fraud reasoning, classification).
- **Why is claim-status cache eviction done via `CacheManager` instead of `@CacheEvict`?**
  Because `transitionStatus()` (the method that actually changes status) is called via
  self-invocation from other methods in the same class - which bypasses Spring's proxy-based AOP
  entirely, so a `@CacheEvict` annotation on it would silently never fire. Calling `CacheManager`
  directly sidesteps that pitfall. The dashboard summary cache, by contrast, uses plain
  `@Cacheable` with a TTL only, since it's always called from outside the class (through the
  proxy) and a slightly-stale aggregate is an acceptable tradeoff for not evicting on every claim change.
- **Why does the frontend's `NEXT_PUBLIC_API_BASE_URL` have to be a Docker build
  ARG, not just a runtime ENV?** Next.js inlines every `NEXT_PUBLIC_*` variable
  into the browser bundle at `next build` time - by the time the container is
  running, it's baked in. It also has to point at `http://localhost:8080`
  (the host), not an internal Docker service name, because the code that reads
  it runs in the user's browser, not inside the Docker network.
- **Why is the JWT stored in `localStorage` instead of an httpOnly cookie?**
  Simplicity for a portfolio-scope SPA - it avoids needing Next.js middleware
  to forward the token on every server-rendered request. The real tradeoff:
  httpOnly cookies aren't readable by injected scripts, so they're the safer
  choice against XSS in a production system; that'd be the first thing to
  change before this went further than a demo.
- **Why `@DataJpaTest` instead of `@SpringBootTest` for the Testcontainers integration test?**
  It only boots JPA infrastructure (repositories, entity manager, Flyway, datasource) - no
  Kafka listeners, no Eureka client, no web layer - so it validates real migrations and JSONB
  mapping against a real Postgres without being coupled to unrelated infrastructure. It's also
  marked `@Testcontainers(disabledWithoutDocker = true)` so it skips cleanly (rather than
  failing the build) in environments where Docker's low-level Engine API isn't reachable, while
  still running for real on a normal developer machine.
- **Why do the Kustomize overlays use the `replicas:` field instead of a patch?** A first
  attempt used a JSON6902 patch targeting `labelSelector: "app"`, which silently matched
  nothing - these Deployments only carry an `app` label on the pod template/selector, not on
  their own top-level `metadata.labels`, which is what `labelSelector` patches actually look
  at. `replicas:` targets by resource name instead, sidestepping the whole label-matching
  question - confirmed by inspecting the rendered `kubectl kustomize` output, not just assumed.
- **Why does IRSA (IAM Roles for Service Accounts) need a Kubernetes ServiceAccount, not just
  an IAM role?** Terraform's `document_service_irsa` role trusts the EKS OIDC provider for a
  specific `namespace:serviceaccount` pair (`smartclaim:document-service`) - that trust
  relationship has nothing to attach to unless a K8s ServiceAccount by that exact name exists
  *and* the pod actually runs under it (`serviceAccountName`). Neither existed until this was
  caught during review: the Helm chart had no ServiceAccount template at all, so every pod
  silently used the namespace's `default` account. Fixed in `templates/serviceaccount.yaml`
  (see `docs/deployment.md`).
