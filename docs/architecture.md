# Architecture

SmartClaim AI is an event-driven microservices platform on Spring Boot 3 / Java 17, with
Kafka as the async backbone, schema-per-service PostgreSQL, Redis for hot-path reads, and
S3-compatible storage for documents.

```
                                   Next.js Frontend
                                   (Customer/Analyst/Manager/Admin)
                                               |
                                          HTTPS (JWT)
                                               v
                                    API Gateway (Spring Cloud Gateway)
                                    - validates JWT at the edge
                                    - routes by path to backing services
                     ------------------+-------------+----------------
                     v                 v             v                v
              user-service      claim-service  document-service   (others via gateway)
              auth, RBAC        CRUD, status   upload -> S3
                     |                 |             |
                 userdb (PG)      claimdb (PG)   documentdb (PG) + S3/MinIO
                                       |
                                       | publishes/consumes
                                       v
                        -----------------------------------------
                                        Kafka
                         claim.created . document.uploaded
                         claim.validated . ai.review.requested
                         ai.review.completed . fraud.review.*
                         claim.approved/rejected . status.updated
                         audit.event.created . notification.*
                        -----------------------------------------
                            v           v            v
                   ai-review-service  audit-service  notification-service
                   OpenAI/Claude +    (append-only)
                   validation
                       aidb (PG)     auditdb (PG)   notificationdb (PG)

  Cross-cutting: Redis (claim-status + dashboard cache)
                 Config Server (Spring Cloud Config, native profile)
                 Discovery: Eureka locally -> native K8s DNS on EKS (Phase 10)
                 Observability: Micrometer -> Prometheus -> Grafana; CloudWatch in AWS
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
