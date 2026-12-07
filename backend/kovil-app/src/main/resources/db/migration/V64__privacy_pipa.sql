-- V64: PIPA compliance (com.kovil.privacy). Versioned legal documents, per-user acceptance records,
-- account deletion with delayed PII anonymization, personal-data export jobs, retention rules and
-- the 국외이전 (cross-border transfer) register. ADR-038, PIPA art. 15, 28-8, 30, 34; 전자상거래법 제6조.
SET lock_timeout = '3s';

-- Terms, privacy policy (개인정보 처리방침) and other consent documents. Each change = new version row.
CREATE TABLE legal_document (
    id           UUID        PRIMARY KEY,
    kind         TEXT        NOT NULL CHECK (kind IN ('TERMS','PRIVACY_POLICY','MARKETING')),
    version      TEXT        NOT NULL CHECK (version ~ '^[0-9]+\.[0-9]+(\.[0-9]+)?$'),
    title        TEXT        NOT NULL CHECK (length(title) BETWEEN 1 AND 200),
    body         TEXT        NOT NULL CHECK (length(body) BETWEEN 1 AND 100000),
    required     BOOLEAN     NOT NULL,
    effective_at TIMESTAMPTZ NOT NULL,
    created_by   UUID,
    created_at   TIMESTAMPTZ NOT NULL DEFAULT now(),
    UNIQUE (kind, version)
);
CREATE INDEX legal_document_current ON legal_document (kind, effective_at DESC);

-- Append-only acceptance evidence. One row per user and document version; never updated or deleted
-- by the app, so a re-consent after a version bump leaves the earlier record intact.
CREATE TABLE legal_acceptance (
    user_id      BIGINT      NOT NULL REFERENCES users(id),
    document_id  UUID        NOT NULL REFERENCES legal_document(id),
    source       TEXT        NOT NULL CHECK (source IN ('SIGNUP','SETTINGS','RECONSENT')),
    accepted_at  TIMESTAMPTZ NOT NULL DEFAULT now(),
    PRIMARY KEY (user_id, document_id)
);

-- Soft delete: status DELETED blocks login immediately; PII columns are cleared by the purge job
-- once pii_purge_after passes (transaction records are kept for their statutory period).
ALTER TABLE users
    ADD COLUMN deleted_at      TIMESTAMPTZ,
    ADD COLUMN pii_purge_after TIMESTAMPTZ,
    ADD COLUMN anonymized_at   TIMESTAMPTZ,
    ADD CONSTRAINT users_deleted_consistent CHECK (deleted_at IS NULL OR status = 'DELETED');
CREATE INDEX users_pii_purge_due ON users (pii_purge_after)
    WHERE deleted_at IS NOT NULL AND anonymized_at IS NULL;

-- Legal retention periods. Statute references are for counsel to verify (see docs/06-operations.md).
CREATE TABLE retention_rule (
    category       TEXT        PRIMARY KEY,
    retain_months  INT         NOT NULL CHECK (retain_months > 0),
    legal_basis    TEXT        NOT NULL,
    description    TEXT        NOT NULL
);
INSERT INTO retention_rule (category, retain_months, legal_basis, description) VALUES
    ('ORDER_RECORD',   60, '전자상거래법 제6조 (계약·청약철회 기록)',    'Contract and order records, 5 years'),
    ('PAYMENT_RECORD', 60, '전자상거래법 제6조 (대금결제·재화 공급 기록)', 'Payment and supply records, 5 years'),
    ('DISPUTE_RECORD', 36, '전자상거래법 제6조 (소비자 불만·분쟁처리 기록)', 'Consumer complaint and dispute records, 3 years'),
    ('ACCESS_LOG',      3, '통신비밀보호법 (접속기록)',                  'Login and access logs, 3 months');

-- Personal-data export (PIPA art. 35-2 style subject access). Async: PENDING -> READY | FAILED.
CREATE TABLE personal_data_export (
    id            UUID        PRIMARY KEY,
    user_id       BIGINT      NOT NULL REFERENCES users(id),
    status        TEXT        NOT NULL CHECK (status IN ('PENDING','READY','FAILED','EXPIRED')),
    object_key    TEXT,
    expires_at    TIMESTAMPTZ,
    failure_code  TEXT,
    requested_at  TIMESTAMPTZ NOT NULL DEFAULT now(),
    completed_at  TIMESTAMPTZ,
    CHECK ((status = 'READY') = (object_key IS NOT NULL)),
    CHECK (status <> 'READY' OR expires_at IS NOT NULL)
);
CREATE INDEX personal_data_export_pending ON personal_data_export (requested_at) WHERE status = 'PENDING';
CREATE INDEX personal_data_export_expiry ON personal_data_export (expires_at) WHERE status = 'READY';
-- At most one open export per subject.
CREATE UNIQUE INDEX personal_data_export_open ON personal_data_export (user_id)
    WHERE status IN ('PENDING','READY');

-- 국외이전 register (PIPA art. 28-8). A vendor with disclosed = false must not receive personal data.
CREATE TABLE cross_border_transfer (
    vendor              TEXT        PRIMARY KEY,
    purpose             TEXT        NOT NULL,
    destination         TEXT        NOT NULL CHECK (length(destination) BETWEEN 1 AND 100),
    data_items          TEXT        NOT NULL,
    disclosed           BOOLEAN     NOT NULL DEFAULT FALSE,
    disclosed_at        TIMESTAMPTZ,
    contract_ref        TEXT,
    CHECK (disclosed = (disclosed_at IS NOT NULL)),
    CHECK (NOT disclosed OR contract_ref IS NOT NULL)
);
INSERT INTO cross_border_transfer (vendor, purpose, destination, data_items) VALUES
    ('AWS Bedrock (Claude, Global cross-region)', 'LLM features (support, seller assistant)',
     'Global cross-region routing', 'PII-redacted prompt text'),
    ('Sentry',        'Error monitoring',        'US', 'IP address, device info (PII stripped where possible)'),
    ('Grafana Cloud', 'Metrics and logs',        'US', 'Hashed user id, IP (truncated)'),
    ('Cloudflare',    'CDN, WAF, Turnstile',     'Global', 'IP address, cookies'),
    ('Expo Push',     'Push notifications',      'US', 'Device push token');

INSERT INTO permission (code, description) VALUES
    ('privacy:policy:write',    'Publish a new version of a legal or privacy document'),
    ('privacy:transfer:read',   'Read the 국외이전 register and retention rules'),
    ('privacy:transfer:write',  'Record disclosure of a cross-border transfer'),
    ('privacy:retention:read',  'Read retention rules');

INSERT INTO role_permission (role, permission) VALUES
    ('ADMIN',  'privacy:policy:write'),
    ('ADMIN',  'privacy:transfer:read'),
    ('ADMIN',  'privacy:transfer:write'),
    ('ADMIN',  'privacy:retention:read'),
    ('STAFF',  'privacy:transfer:read'),
    ('STAFF',  'privacy:retention:read');
