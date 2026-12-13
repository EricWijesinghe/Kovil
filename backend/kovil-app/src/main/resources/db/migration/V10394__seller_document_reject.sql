-- Per-document rejection reason (S-02). Set by an admin reviewer, cleared when the applicant
-- uploads a replacement for that document type.
ALTER TABLE seller_application_document ADD COLUMN reject_reason TEXT
    CHECK (reject_reason IS NULL OR length(reject_reason) BETWEEN 1 AND 500);
