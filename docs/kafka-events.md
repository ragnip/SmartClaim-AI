# Kafka Event Flow

All topics are keyed by `claimId` (String), guaranteeing per-claim ordering.
Payload contracts live in `libs/common-events` as Java records so producers and
consumers across services share one compiled-checked schema. Topic name
constants live in `com.smartclaim.common.events.KafkaTopics`.

Suggested partitions/replication: 6 partitions / RF=3 in prod (EKS), 1/1 locally
(the local Kafka broker auto-creates topics on first publish - no manual
provisioning script needed).

Serialization: `JsonSerializer`/`JsonDeserializer` (Jackson, via spring-kafka),
configured once in `config-repo/application.yml` for every service. Since every
service depends on the same `common-events` jar, the deserializer resolves the
concrete event type from the producer's type header automatically - no
per-listener default-type mapping needed.

| Topic | Producer | Consumer(s) | Event record | Status |
|---|---|---|---|---|
| `claim.created` | claim-service | audit-service | `ClaimCreatedEvent` | wired (Phase 4) |
| `document.uploaded` | document-service | claim-service, audit-service | `DocumentUploadedEvent` | wired (Phase 4) |
| `claim.validated` | claim-service | audit-service | `ClaimValidatedEvent` | wired (Phase 4) |
| `ai.review.requested` | claim-service | ai-review-service | `AiReviewRequestedEvent` | wired (Phase 5) - runs the full AI pipeline, see docs/ai-workflow.md |
| `ai.review.completed` | ai-review-service | claim-service, audit-service | `AiReviewCompletedEvent` | wired (Phase 5) |
| `fraud.review.required` | ai-review-service | *(none yet)* | `FraudReviewRequiredEvent` | published (Phase 5) but not yet consumed - needs an analyst-assignment-aware recipient before notification-service can act on it |
| `claim.approved` / `claim.rejected` | claim-service | audit-service, notification-service | `ClaimDecisionEvent` (decision field picks the topic) | wired (Phase 4) |
| `claim.status.updated` | claim-service | audit-service, notification-service | `ClaimStatusUpdatedEvent` | wired (Phase 4) |
| `audit.event.created` | *(none yet)* | reserved for future downstream analytics | `AuditEventCreatedEvent` | not published - nothing consumes it yet |
| `notification.requested` | *(none yet)* | *(none yet)* | `NotificationRequestedEvent` | reserved - the analyst "request missing documents" action is a direct synchronous write in notification-service today, not a Kafka round-trip, since it has a single already-known recipient |

## Event-carried state, on purpose

`ClaimCreatedEvent`, `ClaimStatusUpdatedEvent`, and `ClaimDecisionEvent` all
carry `customerId` even though the consumer could theoretically look it up
elsewhere. This is deliberate: notification-service needs to know who to
notify without a synchronous call back into claim-service. Similarly,
claim-service keeps its own local `claim_uploaded_document_types` projection
(populated purely from `document.uploaded` events) instead of calling
document-service synchronously to check which documents have arrived - a
standard event-driven-microservices denormalization pattern.

## End-to-end sequence

```mermaid
sequenceDiagram
    actor Customer
    participant CS as claim-service
    participant DS as document-service
    participant K as Kafka
    participant AI as ai-review-service
    participant NS as notification-service
    participant AU as audit-service
    actor Analyst

    Customer->>CS: POST /api/claims
    CS->>K: claim.created
    K-->>AU: (record)

    Customer->>DS: POST /api/documents/claims/{id}
    DS->>K: document.uploaded
    K-->>CS: (update local projection)
    K-->>AU: (record)
    Note over CS: first doc: SUBMITTED -> DOCUMENTS_PENDING

    Note over CS: once all required doc types seen
    CS->>K: claim.validated
    CS->>K: ai.review.requested (AUTO_VALIDATION)
    K-->>AI: consume

    AI->>AI: call provider (mock/Anthropic/OpenAI),<br/>validate schema + confidence, apply fallback
    AI->>K: ai.review.completed (+ fraud.review.required if high risk)
    K-->>CS: PENDING_AI_REVIEW -> PENDING_ANALYST_REVIEW
    CS->>K: claim.status.updated
    K-->>NS: notify customer
    K-->>AU: (record)

    Analyst->>CS: PATCH /api/claims/{id}/decision
    CS->>K: claim.approved / claim.rejected
    CS->>K: claim.status.updated
    K-->>NS: notify customer
    K-->>AU: (record)
```

1. Customer submits claim -> `claim.created`
2. Customer uploads document(s) -> `document.uploaded` (repeated per file). claim-service
   records each into its local projection; on the very first one it moves `SUBMITTED -> DOCUMENTS_PENDING`.
3. Once the projection contains every document type the claim's category requires,
   claim-service transitions `DOCUMENTS_PENDING -> VALIDATED` -> publishes `claim.validated`,
   then immediately `VALIDATED -> PENDING_AI_REVIEW` -> publishes `ai.review.requested` (trigger=`AUTO_VALIDATION`).
   An analyst can also manually re-trigger this via `POST /api/claims/{id}/ai-review/retrigger` (trigger=`MANUAL_RETRIGGER`).
4. ai-review-service calls the configured provider (mock/Anthropic/OpenAI), validates the JSON
   response against the expected schema and confidence threshold, applies `review_rules` fallback
   if confidence is low, persists the result -> `ai.review.completed` (+ `fraud.review.required`
   if the risk score exceeds threshold). See `docs/ai-workflow.md` for the full pipeline.
5. claim-service consumes `ai.review.completed` -> `PENDING_AI_REVIEW -> PENDING_ANALYST_REVIEW` -> publishes `claim.status.updated`
6. Analyst approves/rejects via REST -> `claim.approved`/`claim.rejected` + `claim.status.updated`
7. audit-service consumes every event above -> durable `audit_events` row per event, keyed by claimId
8. notification-service consumes `claim.status.updated` and `claim.approved`/`claim.rejected` -> creates an IN_APP `Notification` for the claim's customer

Every status transition after creation flows through `ClaimService.transitionStatus()`,
which updates the DB, records `claim_status_history`, and publishes `claim.status.updated`
in one place - so every transition (customer-driven, analyst-driven, or system-driven via
a Kafka consumer) is captured consistently.
