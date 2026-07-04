CREATE TABLE claim_categories (
    id UUID PRIMARY KEY,
    name VARCHAR(255) NOT NULL UNIQUE,
    required_documents JSONB NOT NULL DEFAULT '[]',
    created_at TIMESTAMP NOT NULL DEFAULT now()
);

CREATE TABLE claims (
    id UUID PRIMARY KEY,
    claim_number VARCHAR(50) NOT NULL UNIQUE,
    policy_number VARCHAR(100) NOT NULL,
    customer_id UUID NOT NULL,
    category_id UUID NOT NULL REFERENCES claim_categories(id),
    description TEXT NOT NULL,
    claim_amount NUMERIC(14, 2) NOT NULL,
    status VARCHAR(30) NOT NULL,
    assigned_analyst_id UUID,
    created_at TIMESTAMP NOT NULL DEFAULT now(),
    updated_at TIMESTAMP NOT NULL DEFAULT now()
);

CREATE INDEX idx_claims_status ON claims(status);
CREATE INDEX idx_claims_customer_id ON claims(customer_id);
CREATE INDEX idx_claims_assigned_analyst_id ON claims(assigned_analyst_id);

CREATE TABLE claim_status_history (
    id UUID PRIMARY KEY,
    claim_id UUID NOT NULL REFERENCES claims(id) ON DELETE CASCADE,
    previous_status VARCHAR(30),
    new_status VARCHAR(30) NOT NULL,
    changed_by UUID NOT NULL,
    reason TEXT,
    created_at TIMESTAMP NOT NULL DEFAULT now()
);

CREATE INDEX idx_claim_status_history_claim_id ON claim_status_history(claim_id);

-- Sample categories so the app is demoable without real insurance data (see sample-data/ once added).
INSERT INTO claim_categories (id, name, required_documents) VALUES
    (gen_random_uuid(), 'Auto', '["CLAIM_FORM", "POLICE_REPORT", "REPAIR_ESTIMATE"]'),
    (gen_random_uuid(), 'Home', '["CLAIM_FORM", "REPAIR_ESTIMATE", "PROOF_OF_OWNERSHIP"]'),
    (gen_random_uuid(), 'Health', '["CLAIM_FORM", "HOSPITAL_INVOICE", "DISCHARGE_SUMMARY"]');
