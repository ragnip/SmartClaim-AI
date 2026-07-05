# Database Schema (schema-per-service)

Each service owns and migrates its own database independently via Flyway
(`services/<service>/src/main/resources/db/migration`). All 6 databases run on
a single Postgres instance locally (see `infra/docker/postgres-init/init-databases.sh`);
in AWS each maps to its own database inside one Aurora PostgreSQL cluster (see
`infra/terraform/rds.tf`).

## claimdb - the central schema

```mermaid
erDiagram
    CLAIM_CATEGORIES ||--o{ CLAIMS : categorizes
    CLAIMS ||--o{ CLAIM_STATUS_HISTORY : "has history"
    CLAIMS ||--o{ CLAIM_UPLOADED_DOCUMENT_TYPES : "tracks uploads for"

    CLAIM_CATEGORIES {
        uuid id PK
        string name
        jsonb required_documents
        timestamp created_at
    }
    CLAIMS {
        uuid id PK
        string claim_number UK
        string policy_number
        uuid customer_id "user-service FK (no cross-DB FK)"
        uuid category_id FK
        text description
        numeric claim_amount
        string status
        uuid assigned_analyst_id
        timestamp created_at
        timestamp updated_at
    }
    CLAIM_STATUS_HISTORY {
        uuid id PK
        uuid claim_id FK
        string previous_status
        string new_status
        uuid changed_by
        text reason
        timestamp created_at
    }
    CLAIM_UPLOADED_DOCUMENT_TYPES {
        uuid id PK
        uuid claim_id FK
        string document_type
        timestamp uploaded_at
    }
```

`claim_uploaded_document_types` is a local read-model projection built purely from
`document.uploaded` Kafka events (see `docs/kafka-events.md`) - not a source of truth
(document-service owns the real document records) - so claim-service can decide when a claim
is validated without a synchronous cross-service call.

`claims.status`: `SUBMITTED -> DOCUMENTS_PENDING -> VALIDATED -> PENDING_AI_REVIEW -> PENDING_ANALYST_REVIEW -> APPROVED | REJECTED | INFO_REQUESTED`

The other five databases are simpler (no intra-database foreign keys beyond a straightforward
join table), so they're listed as plain column lists below rather than diagrammed.

## userdb (user-service)
```
roles            id PK, name UNIQUE (CUSTOMER, CLAIMS_ANALYST, MANAGER, ADMIN)
users            id PK, email UNIQUE, password_hash, full_name, phone, is_active, created_at, updated_at
user_roles       user_id FK, role_id FK   (composite PK)
```

## documentdb (document-service)
```
claim_documents  id PK, claim_id, document_type, s3_bucket, s3_key, original_filename,
                 content_type, size_bytes, uploaded_by, uploaded_at
```

## aidb (ai-review-service)
```
ai_recommendations  id PK, claim_id, claim_summary, claim_category, missing_documents JSONB,
                    fraud_risk_score, fraud_risk_reason, recommended_action, confidence_score,
                    raw_response JSONB, model_provider, model_name, created_at
fraud_scores        id PK, claim_id, score, risk_level, reasoning, created_at
review_rules        id PK, rule_name, condition_expr, fallback_action, active
```

## notificationdb (notification-service)
```
notifications  id PK, recipient_user_id, claim_id, channel, subject, message, status, created_at, sent_at
```

## auditdb (audit-service)
```
audit_events  id PK, entity_type, entity_id, event_type, actor_id, payload JSONB, created_at
```

Migrations are intentionally disabled (`spring.flyway.enabled: false` in each
service's config-repo entry) until Phase 3 adds the first `V1__init.sql` per
service - flipped to `true` at that point.
