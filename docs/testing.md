# Testing Strategy

Three layers, each catching a different class of bug - none of them redundant with the others.

## 1. Unit tests (JUnit 5 + Mockito + AssertJ)

Fast, no infrastructure, run on every `mvn test`. Collaborators (repositories, Kafka
publishers, external clients) are mocked so these tests isolate business logic:

- `user-service` - `AuthServiceTest`: registration/login, password hashing delegated to
  `PasswordEncoder`, duplicate-email and invalid-credential rejection.
- `claim-service` - `ClaimServiceTest`: claim creation, the terminal-status guard on
  `decide()`, the document-driven auto-validation state machine
  (`SUBMITTED -> DOCUMENTS_PENDING -> VALIDATED -> PENDING_AI_REVIEW`), and the
  owner-or-privileged-role access check.
- `ai-review-service`:
  - `AiResponseValidatorTest` - every schema-violation case (blank fields, out-of-range scores).
  - `MockAiClientTest` - the deterministic risk-scoring formula and its tier thresholds.
  - `AiReviewOrchestratorTest` - the confidence-threshold fallback, the provider-failure
    fallback, missing-document computation, and the fraud-risk-threshold event publish -
    the highest-value test class in the suite, since it exercises the actual decision logic
    around untrusted AI output.

Two real bugs were caught by actually running these (not just writing them): `User.getId()`
and `Claim.getId()` are `@GeneratedValue`-managed with no public setter, so a freshly
constructed-but-never-persisted test entity has a `null` id - `AuthService.buildAuthResponse()`
and `ClaimService.transitionStatus()` both dereference it. Fixed with
`ReflectionTestUtils.setField(entity, "id", UUID.randomUUID())`, the standard pattern for this
in Spring JPA unit tests.

## 2. Integration tests (Testcontainers)

`ClaimRepositoryIntegrationTest` boots a real Postgres container, runs Flyway's actual
migrations against it, and verifies:
- the three seeded claim categories are present,
- a `Claim` round-trips through Hibernate correctly (including the JSONB
  `required_documents` mapping via `@JdbcTypeCode(SqlTypes.JSON)`),
- `findByCustomerIdOrderByCreatedAtDesc` correctly scopes to one customer.

Deliberately scoped to `@DataJpaTest` rather than `@SpringBootTest`: it only boots JPA
infrastructure (repositories, entity manager, Flyway, datasource) - no Kafka listeners, no
Eureka client, no web layer - so it can't be broken by unrelated infrastructure being
unavailable, and it stays fast.

`@Testcontainers(disabledWithoutDocker = true)` makes this test *skip* (not fail) in
environments where Testcontainers can't reach a working Docker Engine API - notably, some
sandboxes support the `docker` CLI for builds (`docker build`, `docker compose up`) without
exposing the lower-level Engine REST API that `docker-java`/Testcontainers needs for
programmatic container orchestration. On a normal developer machine with Docker Desktop, this
test runs for real.

## 3. End-to-end tests (Playwright)

`frontend/e2e/`:
- `auth-guard.spec.ts` - unauthenticated visits to a protected dashboard or `/` redirect to
  `/login`. Frontend-only (no backend calls happen before the redirect), so this always runs.
- `customer-claim-flow.spec.ts` - registers a brand-new customer (unique, timestamped email,
  so it needs no pre-seeded backend data) and submits a claim end to end, asserting the new
  claim's detail page renders with `SUBMITTED` status. Requires the real stack running
  (`docker compose up`) - api-gateway, user-service, claim-service, and Postgres at minimum.

Run with `npm run test:e2e` from `frontend/`.

**What was actually verified in this environment vs. what wasn't**: `auth-guard.spec.ts` was
run for real against a live `next dev` server and passes. `customer-claim-flow.spec.ts` could
not be executed here - bringing up the backend via `docker compose up` requires pulling
`postgres`/`kafka`/`zookeeper` images, and every attempt (including a bare `docker pull
postgres:16-alpine`) failed with the same network-level error (`httpReadSeeker ... EOF`)
against Docker Hub's CDN from this sandbox - a distinct issue from the Testcontainers Engine
API gap above, since it also blocks a plain `docker pull`. This is an environment network
constraint, not a code issue: the same `docker build` command that produced the frontend image
in Phase 7 succeeded cleanly by pulling `node:22-alpine`, so image pulls do work here in
general - this specific attempt just kept hitting a transient/blocked path for these
particular images. The test is written against the same endpoints and request/response shapes
already exercised by the backend's own test suite and manual API review, but it has not been
run end-to-end here. Worth doing once on a real machine before relying on it.

**A flakiness note worth knowing**: running the auth-guard tests against `next dev` (not
`next build && next start`) immediately after starting the dev server can time out on the
*first* request, because Next.js dev mode compiles each route on demand and two parallel
Playwright workers hitting different cold routes simultaneously can exceed the assertion
timeout. Re-running (or hitting each route once to warm it up first) resolves it - this is a
dev-server characteristic, not an application bug. CI should run against a production build
(`next build` + `next start`) to avoid it entirely.

## What's not covered

Full coverage of all six services' controllers/repositories would be excessive for this
project's scope - the test classes above are chosen to be *representative*: one per
architectural pattern (JWT-issuing service, event-driven state machine, AI-output validation
pipeline, repository/migration correctness, protected-route UI, cross-service E2E flow) rather
than exhaustive. The Anthropic/OpenAI `AiClient` implementations are structurally reviewed but
unverified against the real APIs in this environment (no API key, no outbound network access)
- the same honest caveat noted in `docs/ai-workflow.md`.
