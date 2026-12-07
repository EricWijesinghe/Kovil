SET lock_timeout = '3s';

-- Channel toggles per category. Marketing defaults off; SMS for marketing is an explicit opt-in.
CREATE TABLE notification_preference (
    user_id         BIGINT      PRIMARY KEY REFERENCES users(id),
    service_push    BOOLEAN     NOT NULL DEFAULT TRUE,
    service_sms     BOOLEAN     NOT NULL DEFAULT TRUE,   -- fallback only, after push fails
    service_email   BOOLEAN     NOT NULL DEFAULT TRUE,
    marketing_push  BOOLEAN     NOT NULL DEFAULT FALSE,
    marketing_sms   BOOLEAN     NOT NULL DEFAULT FALSE,
    marketing_email BOOLEAN     NOT NULL DEFAULT FALSE,
    updated_at      TIMESTAMPTZ NOT NULL DEFAULT now()
);

-- Where a consent was given (WEB, APP, API). Evidence for PIPA/GDPR with the timestamp.
ALTER TABLE consent
    ADD COLUMN channel TEXT NOT NULL DEFAULT 'WEB' CHECK (channel IN ('WEB', 'APP', 'API'));

-- At most one active 광고성 정보 수신 동의 per user.
CREATE UNIQUE INDEX consent_marketing_active ON consent (user_id, kind)
    WHERE withdrawn_at IS NULL AND kind = 'MARKETING';

-- Delivery queue. Retry 6 times with backoff, then DLQ (ADR-034). Routing is decided at send time.
CREATE TABLE notify_message (
    id                  UUID        PRIMARY KEY,
    user_id             BIGINT      NOT NULL REFERENCES users(id),
    category            TEXT        NOT NULL CHECK (category IN ('SERVICE', 'MARKETING')),
    template_key        TEXT        NOT NULL,
    locale              TEXT        NOT NULL,
    variables           JSONB       NOT NULL DEFAULT '{}'::jsonb,
    channel             TEXT        CHECK (channel IN ('PUSH', 'SMS', 'EMAIL', 'INAPP')),
    status              TEXT        NOT NULL DEFAULT 'QUEUED'
                        CHECK (status IN ('QUEUED', 'SENT', 'DELIVERED', 'FAILED', 'DLQ')),
    attempts            INT         NOT NULL DEFAULT 0,
    next_attempt_at     TIMESTAMPTZ NOT NULL DEFAULT now(),
    provider_message_id TEXT,
    last_error          TEXT,
    created_at          TIMESTAMPTZ NOT NULL DEFAULT now(),
    sent_at             TIMESTAMPTZ
);
CREATE INDEX notify_message_due ON notify_message (next_attempt_at) WHERE status = 'QUEUED';
