-- Foundations: fixed-window rate counters, notification outbox with channel fallback,
-- per-user marketing consent timestamps, and the settings keys later epics read.

-- Fixed-window counters for the rate limiter. Key is an HMAC of the subject, never a raw IP.
CREATE TABLE rate_counters (
    key          TEXT        PRIMARY KEY,
    window_start TIMESTAMPTZ NOT NULL,
    count        BIGINT      NOT NULL DEFAULT 0
);

-- Consent stamps. A trigger keeps them honest for every write path (profile PATCH, account deletion, admin).
ALTER TABLE users
    ADD COLUMN marketing_consent_at   TIMESTAMPTZ,
    ADD COLUMN marketing_withdrawn_at TIMESTAMPTZ;
UPDATE users SET marketing_consent_at = now() WHERE marketing_opt_in;

CREATE FUNCTION users_marketing_consent_stamp() RETURNS trigger LANGUAGE plpgsql AS $$
BEGIN
    IF NEW.marketing_opt_in IS DISTINCT FROM OLD.marketing_opt_in THEN
        IF NEW.marketing_opt_in THEN
            NEW.marketing_consent_at := now();
        ELSE
            NEW.marketing_withdrawn_at := now();
        END IF;
    END IF;
    RETURN NEW;
END $$;
CREATE TRIGGER users_marketing_consent BEFORE UPDATE OF marketing_opt_in ON users
    FOR EACH ROW EXECUTE FUNCTION users_marketing_consent_stamp();

-- Pinned kind schema. TRANSACTIONAL kinds go out regardless of marketing consent.
-- MARKETING kinds need consent and respect quiet hours. A new kind needs a migration.
CREATE TABLE notify_outbox (
    id              BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    user_id         BIGINT      NOT NULL REFERENCES users(id),
    channel         TEXT        NOT NULL CHECK (channel IN ('PUSH','ALIMTALK','SMS')),
    kind            TEXT        NOT NULL CHECK (kind IN ('ORDER_PAID','ITEM_SHIPPED','ITEM_DELIVERED','REFUND_PROCESSED',
                                                       'SUPPORT_UPDATE','SELLER_ORDER','PROMOTION','PRICE_DROP')),
    category        TEXT        NOT NULL CHECK (category IN ('TRANSACTIONAL','MARKETING')),
    payload         JSONB       NOT NULL,              -- {"text": "..."} rendered by the enqueuer in the user's locale
    status          TEXT        NOT NULL DEFAULT 'PENDING' CHECK (status IN ('PENDING','SENT','FAILED')),
    attempts        INT         NOT NULL DEFAULT 0,
    last_error      TEXT,
    next_attempt_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_at      TIMESTAMPTZ NOT NULL DEFAULT now(),
    sent_at         TIMESTAMPTZ
);
CREATE INDEX notify_outbox_due ON notify_outbox (next_attempt_at) WHERE status = 'PENDING';

INSERT INTO system_settings (key, value, critical) VALUES
    ('orders.auto_confirm_days',       '7',        FALSE),
    ('pricing.reference_window_days',  '30',       FALSE),
    ('notify.quiet_start',             '"21:00"',  TRUE),    -- Asia/Seoul; marketing waits until quiet_end. DEVELOPER-only
    ('notify.quiet_end',               '"08:00"',  TRUE),    -- the legal floor 21:00-08:00 is in code and always applies
    ('notify.push.enabled',            'false',    TRUE),    -- stays false until push credentials exist
    ('notify.alimtalk.enabled',        'false',    TRUE),    -- stays false until AlimTalk templates are approved
    ('points.enabled',                 'false',    TRUE),    -- money kill switches: DEVELOPER-only until enabled
    ('coupons.enabled',                'false',    TRUE),
    ('referral.enabled',               'false',    TRUE),
    ('settlement.enabled',             'false',    TRUE);
