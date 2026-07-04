# Database Schema (schema-per-service)

Each service owns and migrates its own database independently via Flyway
(`services/<service>/src/main/resources/db/migration`). All 6 databases run on
a single Postgres instance locally (see `infra/docker/postgres-init/init-databases.sh`);
in AWS each maps to its own RDS/Aurora instance or cluster.

## userdb (user-service)
```
roles            id PK, name UNIQUE (CUSTOMER, CLAIMS_ANALYST, MANAGER, ADMIN)
users            id PK, email UNIQUE, password_hash, full_name, phone, is_active, created_at, updated_at
user_roles       user_id FK, role_id FK   (composite PK)
```

## claimdb (claim-service)
```
claim_categories             id PK, name, required_documents JSONB, created_at
claims                       id PK, claim_number UNIQUE, policy_number, customer_id, category_id FK,
                             description, claim_amount, status, assigned_analyst_id, created_at, updated_at
claim_status_history         id PK, claim_id FK, previous_status, new_status, changed_by, reason, created_at
claim_uploaded_document_types id PK, claim_id FK, document_type, uploaded_at
```
`claim_uploaded_document_types` (added in Phase 4) is a local read-model projection built purely
from `document.uploaded` Kafka events - not a source of truth (document-service owns the real
document records) - so claim-service can decide when a claim is validated without a synchronous
cross-service call.
`status`: `SUBMITTED -> DOCUMENTS_PENDING -> VALIDATED -> PENDING_AI_REVIEW -> PENDING_ANALYST_REVIEW -> APPROVED | REJECTED | INFO_REQUESTED`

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
