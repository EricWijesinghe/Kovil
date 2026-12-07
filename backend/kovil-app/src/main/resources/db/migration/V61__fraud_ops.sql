-- V61: AI fraud scoring and ops brief (F17-06 scope: fraud rules first, ops assistant). ADR-037.
-- Stores hashes only (device, IP): raw IP and device ids never reach the database.
-- Rule-based score; no model call is needed for fraud decisions in phase 1.
SET lock_timeout = '3s';

-- One row per checkout signal. Feeds device/IP reuse counts across buyers (30 days).
CREATE TABLE fraud_signal (
    id              UUID        PRIMARY KEY,
    order_id        UUID        NOT NULL,
    buyer_id        BIGINT      NOT NULL REFERENCES users(id),
    device_hash     TEXT        NOT NULL CHECK (device_hash ~ '^[0-9a-f]{64}$'),
    ip_hash         TEXT        NOT NULL CHECK (ip_hash ~ '^[0-9a-f]{64}$'),
    ip_country      TEXT        CHECK (ip_country ~ '^[A-Z]{2}$'),
    billing_country TEXT        CHECK (billing_country ~ '^[A-Z]{2}$'),
    created_at      TIMESTAMPTZ NOT NULL DEFAULT now()
);
CREATE INDEX fraud_signal_device ON fraud_signal (device_hash, created_at DESC);
CREATE INDEX fraud_signal_ip     ON fraud_signal (ip_hash, created_at DESC);

CREATE TABLE fraud_assessment (
    id          UUID        PRIMARY KEY,
    order_id    UUID        NOT NULL UNIQUE,
    buyer_id    BIGINT      NOT NULL REFERENCES users(id),
    risk_score  SMALLINT    NOT NULL CHECK (risk_score BETWEEN 0 AND 100),
    action      TEXT        NOT NULL CHECK (action IN ('ALLOW','REVIEW','BLOCK')),
    signals     TEXT[]      NOT NULL DEFAULT '{}',
    created_at  TIMESTAMPTZ NOT NULL DEFAULT now(),
    CHECK ((risk_score >= 50) = (action <> 'ALLOW'))
);
CREATE INDEX fraud_assessment_day ON fraud_assessment (created_at, action);

-- Staff queue. Every REVIEW or BLOCK assessment opens exactly one review item.
CREATE TABLE fraud_review (
    id            UUID        PRIMARY KEY,
    assessment_id UUID        NOT NULL UNIQUE REFERENCES fraud_assessment(id),
    status        TEXT        NOT NULL DEFAULT 'OPEN' CHECK (status IN ('OPEN','APPROVED','BLOCKED')),
    decided_by    UUID,
    decided_at    TIMESTAMPTZ,
    note          TEXT        CHECK (note IS NULL OR length(note) <= 500),
    created_at    TIMESTAMPTZ NOT NULL DEFAULT now(),
    CHECK ((status = 'OPEN') = (decided_at IS NULL))
);
CREATE INDEX fraud_review_open ON fraud_review (created_at) WHERE status = 'OPEN';

-- Daily owner brief. Built from aggregate counts only; no buyer or order identifiers.
CREATE TABLE ops_brief (
    day         DATE        PRIMARY KEY,
    summary     TEXT        NOT NULL CHECK (length(summary) BETWEEN 1 AND 4000),
    source      TEXT        NOT NULL CHECK (source IN ('RULES','BEDROCK')),
    prompt_hash TEXT        NOT NULL CHECK (prompt_hash ~ '^[0-9a-f]{64}$'),
    created_at  TIMESTAMPTZ NOT NULL DEFAULT now()
);

INSERT INTO permission (code, description) VALUES
    ('fraud:assess',       'Run a fraud assessment on an order'),
    ('fraud:review:read',  'List and read the fraud review queue'),
    ('fraud:review:write', 'Approve or block a queued fraud review'),
    ('ops:brief:read',     'Read the daily ops brief');

INSERT INTO role_permission (role, permission) VALUES
    ('ADMIN', 'fraud:assess'),
    ('ADMIN', 'fraud:review:read'),
    ('ADMIN', 'fraud:review:write'),
    ('ADMIN', 'ops:brief:read'),
    ('STAFF', 'fraud:review:read'),
    ('STAFF', 'fraud:review:write');
