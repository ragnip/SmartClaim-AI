CREATE TABLE claim_uploaded_document_types (
    id UUID PRIMARY KEY,
    claim_id UUID NOT NULL REFERENCES claims(id) ON DELETE CASCADE,
    document_type VARCHAR(30) NOT NULL,
    uploaded_at TIMESTAMP NOT NULL DEFAULT now()
);

CREATE INDEX idx_claim_uploaded_document_types_claim_id ON claim_uploaded_document_types(claim_id);
