-- V59: support assistant with consent (F17-05, ADR-037). Consent is versioned; the assistant
-- refuses to answer until the caller accepted the current disclosure. Tickets are the human hand-off.
SET lock_timeout = '3s';

CREATE TABLE support_ai_consent (
    user_id     BIGINT      NOT NULL REFERENCES users(id),
    version     TEXT        NOT NULL CHECK (version ~ '^[0-9A-Za-z._-]{1,32}$'),
    accepted_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    PRIMARY KEY (user_id, version)
);

CREATE TABLE support_ticket (
    id         UUID        PRIMARY KEY,
    user_id    BIGINT      NOT NULL REFERENCES users(id),
    summary    TEXT        NOT NULL CHECK (length(summary) <= 2000),   -- redacted before insert
    status     TEXT        NOT NULL DEFAULT 'OPEN' CHECK (status IN ('OPEN','CLOSED')),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now()
);
CREATE INDEX support_ticket_user ON support_ticket (user_id, created_at DESC);

INSERT INTO permission (code, description) VALUES
    ('support:assist:use', 'Use the support assistant (after recorded consent)');

INSERT INTO role_permission (role, permission) VALUES
    ('CUSTOMER', 'support:assist:use');

-- Off by default; no model call leaves the region in phase 1 (ADR-037).
INSERT INTO feature_flag (key, enabled, rollout_pct, target_roles, kill_switch) VALUES
    ('ai.support_assistant', FALSE, 100, ARRAY['CUSTOMER']::TEXT[], FALSE);
