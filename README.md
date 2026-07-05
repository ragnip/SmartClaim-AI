# SmartClaim AI Platform

[![CI](https://github.com/ragnip/SmartClaim-AI/actions/workflows/ci.yml/badge.svg)](https://github.com/ragnip/SmartClaim-AI/actions/workflows/ci.yml)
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
- [x] **Phase 11** - README polish, Mermaid architecture/ER/sequence diagrams, real screenshots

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
