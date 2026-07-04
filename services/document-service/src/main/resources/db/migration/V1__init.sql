CREATE TABLE claim_documents (
    id UUID PRIMARY KEY,
    claim_id UUID NOT NULL,
    document_type VARCHAR(30) NOT NULL,
    s3_bucket VARCHAR(255) NOT NULL,
    s3_key VARCHAR(1024) NOT NULL,
    original_filename VARCHAR(500) NOT NULL,
    content_type VARCHAR(255) NOT NULL,
    size_bytes BIGINT NOT NULL,
    uploaded_by UUID NOT NULL,
    uploaded_at TIMESTAMP NOT NULL DEFAULT now()
);

CREATE INDEX idx_claim_documents_claim_id ON claim_documents(claim_id);
