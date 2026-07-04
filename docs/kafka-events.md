# Kafka Event Flow

All topics are keyed by `claimId` (String), guaranteeing per-claim ordering.
Payload contracts live in `libs/common-events` as Java records so producers and
consumers across services share one compiled-checked schema. Topic name
constants live in `com.smartclaim.common.events.KafkaTopics`.

Suggested partitions/replication: 6 partitions / RF=3 in prod (EKS), 1/1 locally.

| Topic | Producer | Consumer(s) | Event record |
|---|---|---|---|
| `claim.created` | claim-service | audit-service, notification-service | `ClaimCreatedEvent` |
| `document.uploaded` | document-service | claim-service, audit-service | `DocumentUploadedEvent` |
| `claim.validated` | claim-service | ai-review-service, audit-service | `ClaimValidatedEvent` |
| `ai.review.requested` | claim-service | ai-review-service | `AiReviewRequestedEvent` |
| `ai.review.completed` | ai-review-service | claim-service, audit-service, notification-service | `AiReviewCompletedEvent` |
| `fraud.review.required` | ai-review-service | claim-service, notification-service | `FraudReviewRequiredEvent` |
| `claim.approved` / `claim.rejected` | claim-service | audit-service, notification-service | `ClaimDecisionEvent` (decision field picks the topic) |
| `claim.status.updated` | claim-service | audit-service, notification-service, claim-service's own cache-invalidation listener | `ClaimStatusUpdatedEvent` |
| `audit.event.created` | audit-service | reserved for future downstream analytics | `AuditEventCreatedEvent` |
| `notification.requested` | claim-service / ai-review-service (ad-hoc triggers) | notification-service | `NotificationRequestedEvent` |

## End-to-end sequence

1. Customer submits claim -> `claim.created`
2. Customer uploads document(s) -> `document.uploaded` (repeated per file)
3. claim-service checks `claim_categories.required_documents` against uploaded docs -> `claim.validated`
4. On validation, claim-service auto-publishes `ai.review.requested` (also manually re-triggerable by an analyst via REST)
5. ai-review-service calls the LLM (or mock), validates the JSON response against the expected schema and confidence threshold, applies `review_rules` fallback if confidence is low, persists the result -> `ai.review.completed` (+ `fraud.review.required` if the risk score exceeds threshold)
6. claim-service consumes `ai.review.completed` -> sets status `PENDING_ANALYST_REVIEW` -> `claim.status.updated`
7. Analyst approves/rejects via REST -> `claim.approved`/`claim.rejected` + `claim.status.updated`
8. audit-service consumes every event above -> durable `audit_events` row per event
9. notification-service consumes status/decision/fraud events plus explicit `notification.requested` -> sends + records in `notifications`

Kafka producer/consumer wiring lands in Phase 4; the topic contracts and shared
event records are already in place (`libs/common-events`) so Phase 4 only needs
to wire `KafkaTemplate`/`@KafkaListener` around them.
