CREATE TABLE ai_recommendations (
    id UUID PRIMARY KEY,
    claim_id UUID NOT NULL,
    claim_summary TEXT NOT NULL,
    claim_category VARCHAR(255) NOT NULL,
    missing_documents JSONB NOT NULL DEFAULT '[]',
    fraud_risk_score NUMERIC(5, 4) NOT NULL,
    fraud_risk_reason TEXT,
    recommended_action VARCHAR(255) NOT NULL,
    confidence_score NUMERIC(5, 4) NOT NULL,
    raw_response JSONB,
    model_provider VARCHAR(50) NOT NULL,
    model_name VARCHAR(100) NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT now()
);

CREATE INDEX idx_ai_recommendations_claim_id ON ai_recommendations(claim_id);

CREATE TABLE fraud_scores (
    id UUID PRIMARY KEY,
    claim_id UUID NOT NULL,
    score NUMERIC(5, 4) NOT NULL,
    risk_level VARCHAR(20) NOT NULL,
    reasoning TEXT,
    created_at TIMESTAMP NOT NULL DEFAULT now()
);

CREATE INDEX idx_fraud_scores_claim_id ON fraud_scores(claim_id);

CREATE TABLE review_rules (
    id UUID PRIMARY KEY,
    rule_name VARCHAR(255) NOT NULL UNIQUE,
    condition_expr TEXT NOT NULL,
    fallback_action VARCHAR(255) NOT NULL,
    active BOOLEAN NOT NULL DEFAULT TRUE
);

-- Default fallback used when the LLM's confidence_score is below smartclaim.ai.confidence-threshold.
INSERT INTO review_rules (id, rule_name, condition_expr, fallback_action, active) VALUES
    (gen_random_uuid(), 'low-confidence-manual-review', 'confidenceScore < 0.65', 'ROUTE_TO_MANUAL_REVIEW', TRUE);
