# AI Review Workflow

`ai-review-service` runs the AI pipeline when it consumes `ai.review.requested`
(see `docs/kafka-events.md`). It never trusts an LLM's output blindly - every
response is schema-validated and confidence-checked before it's persisted or
acted on.

## Provider selection

Controlled by `smartclaim.ai.provider` (env var `AI_PROVIDER`): `mock` (default),
`anthropic`, or `openai`. All three implement the same `AiClient` interface and
return the identical `AiAnalysisResult` shape, so switching providers requires
no code change anywhere else in the pipeline - only an API key in `.env`.

- **mock** (`MockAiClient`) - needs no credentials. Deterministic: fraud risk
  scales with claim amount (`min(claimAmount / 1,000,000, 0.95)`), which drives
  a risk tier (`low`/`moderate`/`high`) mapped to a recommended action
  (`APPROVE_RECOMMENDED` / `MANUAL_REVIEW` / `ESCALATE_TO_SIU`). This is what
  makes the whole platform demoable without any LLM account.
- **anthropic** (`AnthropicAiClient`) - calls Claude's Messages API
  (`smartclaim.ai.anthropic-model`, default `claude-sonnet-5`).
- **openai** (`OpenAiAiClient`) - calls the Chat Completions API with
  `response_format: {"type": "json_object"}` (`smartclaim.ai.openai-model`,
  default `gpt-4o-mini` - verify this model id is enabled on your account).

Both real clients share `AbstractLlmAiClient`, which extracts the first
`{...}` JSON object out of the model's raw text (defending against a model
that ignores the "no markdown fences" instruction) and parses it into
`AiAnalysisResult` via Jackson's native Java record support.

## What the AI is - and isn't - asked to do

The LLM (or mock) is asked for: `claimSummary`, `claimCategory` (its own
classification - useful for comparing against what the claimant picked),
`fraudRiskScore`, `fraudRiskReason`, `recommendedAction`, `confidenceScore`.

`missingDocuments` is **not** part of that contract. Claim-service already
knows exactly which required document types are missing (a set difference
against its own data) - trusting an LLM to get a purely mechanical comparison
right would be strictly worse than just computing it. `AiReviewOrchestrator`
fetches the claim's `requiredDocuments` (from claim-service) and the
uploaded document types (from document-service) and computes the difference
itself.

## Validation, confidence threshold, and fallback

1. **Schema validation** (`AiResponseValidator`) - rejects the response if any
   field is blank/missing or if `fraudRiskScore`/`confidenceScore` fall
   outside `[0, 1]`. A provider call that throws (network error, non-2xx,
   unparsable JSON) is treated the same way.
2. On validation failure, the orchestrator does **not** discard the claim -
   it substitutes an honest fallback result (`confidenceScore = 0`,
   `recommendedAction = MANUAL_REVIEW`) so the claim is never silently stuck.
3. **Confidence threshold** (`smartclaim.ai.confidence-threshold`, default
   `0.65`) - if the (possibly-fallback) result's `confidenceScore` is below
   this, `recommendedAction` is overridden by the first active `review_rules`
   row (seeded with `low-confidence-manual-review` -> `ROUTE_TO_MANUAL_REVIEW`).
4. The final `AiRecommendation` and `FraudScore` rows are persisted, and
   `ai.review.completed` is published (+ `fraud.review.required` if
   `fraudRiskScore` clears `smartclaim.ai.fraud-risk-threshold`, default `0.70`).

## Cross-service context fetching

`ai-review-service` calls claim-service (`GET /api/claims/{id}`) and
document-service (`GET /api/documents/claims/{claimId}`) via a
`@LoadBalanced` `WebClient` (resolved through Eureka), authenticated with a
short-lived internal JWT minted by `ServiceTokenProvider` (subject
`00000000-0000-0000-0000-000000000000`, role `ADMIN` - satisfies every "owner
or privileged role" check downstream). A second, plain (non-load-balanced)
`WebClient.Builder` is used for the real external LLM APIs, since the
load-balancer filter would otherwise try - and fail - to resolve
`api.anthropic.com`/`api.openai.com` as Eureka service IDs.
