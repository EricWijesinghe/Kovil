-- Per-document rejection of seller application documents (S-02, A-02). A reviewer can reject one
-- document with a reason that the applicant sees next to that slot; re-uploading clears it.
ALTER TABLE seller_application_document
    ADD COLUMN status        TEXT        NOT NULL DEFAULT 'UPLOADED'
        CHECK (status IN ('UPLOADED','REJECTED')),
    ADD COLUMN reject_reason TEXT        CHECK (char_length(reject_reason) BETWEEN 1 AND 500),
    ADD COLUMN rejected_by   BIGINT      REFERENCES users(id),
    ADD COLUMN rejected_at   TIMESTAMPTZ,
    ADD CONSTRAINT seller_application_document_rejection_ck CHECK (
        (status = 'REJECTED' AND reject_reason IS NOT NULL AND rejected_by IS NOT NULL
            AND rejected_at IS NOT NULL)
        OR (status = 'UPLOADED' AND reject_reason IS NULL AND rejected_by IS NULL
            AND rejected_at IS NULL));
