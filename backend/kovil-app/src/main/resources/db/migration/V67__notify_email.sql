-- V67: transactional email. SES bounce/complaint suppression list and the staff preview permission.
-- Addresses are stored as an HMAC blind index only (ADR-039). Template copy is versioned in code
-- (EmailTemplateKey.version), so no template table is needed.
SET lock_timeout = '3s';

CREATE TABLE email_suppression (
    email_hash  TEXT        PRIMARY KEY CHECK (email_hash ~ '^[0-9a-f]{64}$'),
    reason      TEXT        NOT NULL CHECK (reason IN ('PERMANENT_BOUNCE','COMPLAINT','MANUAL')),
    created_at  TIMESTAMPTZ NOT NULL DEFAULT now()
);

INSERT INTO permission (code, description) VALUES
    ('notify:template:preview', 'Preview notification email templates with sample data');

INSERT INTO role_permission (role, permission) VALUES
    ('ADMIN', 'notify:template:preview'),
    ('STAFF', 'notify:template:preview');
