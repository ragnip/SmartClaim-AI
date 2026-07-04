# SmartClaim AI Platform

AI-powered insurance claims processing platform built as a Java/Spring Boot
microservices system: customers submit claims and documents, an AI review
service summarizes claims and scores fraud risk, and claims analysts/managers
work the queue through role-based dashboards.

Built as a full-stack portfolio project demonstrating Spring Boot 3,
microservices, Kafka, PostgreSQL, Redis, Docker/Kubernetes, CI/CD, Next.js,
and LLM API integration.

## Documentation

- [Architecture](docs/architecture.md)
- [Database schema](docs/db-schema.md)
- [Kafka event flow](docs/kafka-events.md)
- [AI review workflow](docs/ai-workflow.md)
- [API list](docs/api-list.md)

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

## Build roadmap

- [x] **Phase 1** - Architecture, repo structure, database schema, API design
- [x] **Phase 2** - Spring Boot microservices setup (this scaffold: parent POM, config/discovery/gateway, bootable service skeletons, JWT wiring, Docker Compose, CI)
- [x] **Phase 3** - PostgreSQL entities, repositories, services, REST APIs (Flyway migrations enabled, full reactor builds clean)
- [x] **Phase 4** - Kafka event-driven workflows (producers/consumers wired for the full claim lifecycle; ai-review-service's consumer is a logging stub pending Phase 5)
- [x] **Phase 5** - AI review service integration (mock/Anthropic/OpenAI behind one interface, schema validation, confidence threshold + rule fallback, cross-service context fetching)
- [x] **Phase 6** - Redis caching (claim-status lookups + manager dashboard summary, both in claim-service)
- [ ] **Phase 7** - Next.js frontend dashboards
- [ ] **Phase 8** - Docker Compose local setup (already scaffolded; revisit once services have real logic)
- [ ] **Phase 9** - Unit, integration, and end-to-end testing
- [ ] **Phase 10** - Kubernetes, Helm, GitHub Actions, AWS deployment
- [ ] **Phase 11** - README polish, architecture diagram, resume bullets

## Prerequisites

- Java 17, Maven 3.9+
- Docker Desktop
- Node 20+ (once frontend lands in Phase 7)

## Local setup

```powershell
cd smartclaim-ai-platform
Copy-Item .env.example .env   # fill in optional LLM API key; everything else has safe dev defaults

# Build the whole multi-module reactor
mvn -q -DskipTests package

# Run everything (Postgres, Redis, Kafka, MinIO, config/discovery/gateway, all 6 services, Prometheus, Grafana)
docker compose up --build
```

Once up:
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
├── frontend/              Next.js dashboards (Phase 7)
├── infra/
│   ├── docker/            Postgres multi-database init script
│   ├── prometheus/        Scrape config for every service's /actuator/prometheus
│   ├── grafana/           Dashboards + provisioning (Phase 9)
│   ├── k8s/               Kustomize base + dev/staging/prod overlays (Phase 10)
│   └── helm/              Helm chart (Phase 10)
├── docs/                  architecture.md, db-schema.md, kafka-events.md, api-list.md
├── .github/workflows/     CI: Maven reactor build+test, compose config validation
└── docker-compose.yml
```

## Interview talking points

- **Why schema-per-service instead of one shared database?** Each service owns
  its data and migrations independently (see `docs/db-schema.md`); this is
  what lets teams deploy services on separate schedules without coordinating
  a shared migration.
- **Why does the API gateway not reuse the `common-security`/`common-web`
  libraries the other six services share?** Those libraries pull in
  `spring-boot-starter-web` (the servlet stack), which conflicts with the
  reactive WebFlux stack Spring Cloud Gateway needs - a real classpath
  conflict worth knowing about before it costs you a debugging afternoon.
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
- **Why is claim-status cache eviction done via `CacheManager` instead of `@CacheEvict`?**
  Because `transitionStatus()` (the method that actually changes status) is called via
  self-invocation from other methods in the same class - which bypasses Spring's proxy-based AOP
  entirely, so a `@CacheEvict` annotation on it would silently never fire. Calling `CacheManager`
  directly sidesteps that pitfall. The dashboard summary cache, by contrast, uses plain
  `@Cacheable` with a TTL only, since it's always called from outside the class (through the
  proxy) and a slightly-stale aggregate is an acceptable tradeoff for not evicting on every claim change.
- **Why doesn't the LLM decide which documents are missing?** Because
  claim-service already knows that deterministically (a set difference against
  its own required-documents list) - asking an LLM to redo a purely mechanical
  comparison would only add a chance of getting it wrong. `AiReviewOrchestrator`
  computes `missingDocuments` itself and only asks the AI for things that
  genuinely need language understanding (summary, fraud reasoning, classification).
