# API List (via API Gateway, base path per service)

Base URL: `http://localhost:8080` (gateway routes defined in
`config-server/src/main/resources/config-repo/api-gateway.yml`)

Endpoints are planned/implemented across Phases 3-6; this is the target surface.

## user-service - `/api/users`, `/api/auth`
| Method | Path | Role | Description |
|---|---|---|---|
| POST | `/api/auth/register` | public | Register (defaults to CUSTOMER; ADMIN can assign other roles) |
| POST | `/api/auth/login` | public | Returns JWT |
| GET | `/api/users/me` | any | Current profile |
| GET | `/api/users` | ADMIN | List/search users |
| PATCH | `/api/users/{id}/roles` | ADMIN | Assign/revoke roles |

## claim-service - `/api/claims`, `/api/claim-categories`, `/api/dashboard`
| Method | Path | Role | Description |
|---|---|---|---|
| POST | `/api/claims` | CUSTOMER | Submit a claim |
| GET | `/api/claims` | ANALYST, MANAGER, ADMIN | Search/filter |
| GET | `/api/claims/mine` | CUSTOMER | Own claim history |
| GET | `/api/claims/{id}` | owner or ANALYST+ | Claim detail incl. status history |
| GET | `/api/claims/{id}/status` | owner or ANALYST+ | Redis-cached fast status lookup |
| PATCH | `/api/claims/{id}/assign` | MANAGER, ADMIN | Assign to analyst |
| PATCH | `/api/claims/{id}/decision` | ANALYST, MANAGER | Approve/reject/request-info |
| POST | `/api/claims/{id}/ai-review/retrigger` | ANALYST, MANAGER | Manually re-request AI review |
| GET | `/api/claim-categories` | any authenticated | List categories (CUSTOMER needs this to pick one when submitting a claim) |
| POST/PUT | `/api/claim-categories` | ADMIN | Manage categories + required-document rules |
| GET | `/api/dashboard/manager/summary` | MANAGER, ADMIN | Volume, avg processing time, approval/rejection & fraud-risk trends, analyst workload |
| GET | `/api/dashboard/admin/summary` | ADMIN | User/role counts, category/rule config summary |

## document-service - `/api/documents`
| Method | Path | Role | Description |
|---|---|---|---|
| POST | `/api/documents/claims/{claimId}` | CUSTOMER, ANALYST+ | Upload (multipart -> S3/MinIO) |
| GET | `/api/documents/claims/{claimId}` | any authenticated | List metadata |
| GET | `/api/documents/{id}/download-url` | any authenticated | Pre-signed S3 URL (15 min TTL) |

> Role-based only for now: verifying the caller actually owns `claimId` requires a
> service-to-service call to claim-service (or an event-carried denormalized copy of
> ownership), which is deferred to a later phase.

## ai-review-service - `/api/ai-review`, `/api/review-rules`
| Method | Path | Role | Description |
|---|---|---|---|
| GET | `/api/ai-review/claims/{claimId}` | ANALYST, MANAGER, ADMIN | Latest AI recommendation + confidence + raw response |
| GET | `/api/ai-review/claims/{claimId}/fraud-score` | ANALYST, MANAGER, ADMIN | Fraud score + reasoning |
| GET/POST | `/api/review-rules` | ADMIN | Manage fallback rules |

## notification-service - `/api/notifications`
| Method | Path | Role | Description |
|---|---|---|---|
| GET | `/api/notifications/mine` | any | Own notification history |
| POST | `/api/notifications/request-documents` | ANALYST | Trigger "missing documents" notification to customer |

## audit-service - `/api/audit`
| Method | Path | Role | Description |
|---|---|---|---|
| GET | `/api/audit/claims/{claimId}` | ANALYST, MANAGER, ADMIN | Full chronological audit trail for a claim |
| GET | `/api/audit/events` | ADMIN | Global search (entity type, actor, date range) |
