# Architecture

SmartClaim AI is an event-driven microservices platform on Spring Boot 3 / Java 17, with
Kafka as the async backbone, schema-per-service PostgreSQL, Redis for hot-path reads, and
S3-compatible storage for documents.

```mermaid
flowchart TB
    FE["Next.js Frontend<br/>Customer / Analyst / Manager / Admin"]
    FE -->|"HTTPS + JWT"| GW

    subgraph edge["Edge"]
        GW["API Gateway<br/>JWT validation + routing"]
    end

    subgraph services["Spring Boot Microservices"]
        US["user-service<br/>auth, RBAC"]
        CS["claim-service<br/>CRUD, status, risk, Redis cache"]
        DS["document-service<br/>upload"]
        AI["ai-review-service<br/>LLM + mock, validation"]
        NS["notification-service"]
        AU["audit-service<br/>append-only"]
    end

    GW --> US & CS & DS & AI & NS & AU

    K{{"Kafka<br/>claim.*, document.uploaded,<br/>ai.review.*, fraud.review.*"}}
    CS <-->|"produces + consumes"| K
    DS -->|"document.uploaded"| K
    AI <-->|"ai.review.*"| K
    NS -->|"consumes"| K
    AU -->|"consumes everything"| K

    PG[("PostgreSQL<br/>schema per service")]
    Redis[("Redis")]
    S3[("S3 / MinIO")]

    US --> PG
    CS --> PG
    CS --> Redis
    DS --> PG
    DS --> S3
    AI --> PG
    NS --> PG
    AU --> PG

    CFG["Config Server"] -.-> services
    DISC["Discovery Server (Eureka)<br/>local only - native K8s DNS on EKS"] -.-> services

    Prom["Prometheus"] -.->|scrapes /actuator/prometheus| services
    Prom --> Graf["Grafana"]
```

## Key decisions

| Decision | Rationale |
|---|---|
| Schema-per-service, one Postgres instance locally, separate RDS/Aurora per service in prod | Enforces service data ownership without paying for N RDS instances in dev |
| Kafka topic per domain event, keyed by `claimId` | Guarantees ordering of events for a given claim across consumers |
| `claim.validated` is distinct from `ai.review.requested` | Decouples "documents are sufficient" from "trigger AI analysis" so analysts can manually re-trigger review later |
| AI output validated against a strict JSON schema + confidence threshold + rule-based fallback | LLM output is untrusted input - never persisted or acted on without validation |
| Redis cache on claim-status and dashboard aggregates, invalidated on `claim.status.updated` | Meets the <150ms claim-status SLA under the 50K claims/day design target |
| audit-service consumes *all* domain events | Single source of truth for compliance/audit trail, independent of any one service's DB retention |
| API Gateway does not depend on common-security/common-web | Those pull in `spring-boot-starter-web` (servlet stack), which conflicts with the reactive WebFlux stack Spring Cloud Gateway requires |

See also: [db-schema.md](db-schema.md), [kafka-events.md](kafka-events.md), [api-list.md](api-list.md).
