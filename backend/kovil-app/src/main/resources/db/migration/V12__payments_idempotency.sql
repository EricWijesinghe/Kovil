-- V12 payments, webhook inbox, idempotency keys (ADR-031, ADR-004, 03 §9.4, §10.6-10.7).
-- Depends on V11 (orders.id is UUIDv7). Toss keys: payment_intent.id is the Toss Idempotency-Key.
SET lock_timeout = '3s';

CREATE TABLE payment_intent (
    id                UUID        PRIMARY KEY,                       -- UUIDv7, also Toss Idempotency-Key
    order_id          UUID        NOT NULL UNIQUE REFERENCES orders(id),
    buyer_id          BIGINT      NOT NULL REFERENCES users(id),
    amount_krw        BIGINT      NOT NULL CHECK (amount_krw > 0),
    state             TEXT        NOT NULL DEFAULT 'CREATED'
                      CHECK (state IN ('CREATED','CONFIRMING','CONFIRMED','FAILED','EXPIRED')),
    toss_payment_key  TEXT        UNIQUE,
    failure_code      TEXT,
    expires_at        TIMESTAMPTZ NOT NULL,
    created_at        TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at        TIMESTAMPTZ NOT NULL DEFAULT now()
);
CREATE INDEX payment_intent_state_expiry ON payment_intent (state, expires_at);

CREATE TABLE payment (
    id                UUID        PRIMARY KEY,                       -- UUIDv7, also Toss cancel Idempotency-Key
    intent_id         UUID        NOT NULL UNIQUE REFERENCES payment_intent(id),
    toss_payment_key  TEXT        NOT NULL UNIQUE,
    amount_krw        BIGINT      NOT NULL CHECK (amount_krw > 0),
    method            TEXT,
    is_domestic_card  BOOLEAN,
    status            TEXT        NOT NULL DEFAULT 'APPROVED'
                      CHECK (status IN ('APPROVED','CANCELED')),
    approved_at       TIMESTAMPTZ,
    canceled_at       TIMESTAMPTZ,
    created_at        TIMESTAMPTZ NOT NULL DEFAULT now()
);

-- Amount in the payment row must equal the intent amount. Deferred so the check runs at commit.
CREATE FUNCTION payment_amount_matches_intent() RETURNS trigger LANGUAGE plpgsql AS $$
BEGIN
    IF NEW.amount_krw <> (SELECT amount_krw FROM payment_intent WHERE id = NEW.intent_id) THEN
        RAISE EXCEPTION 'payment amount differs from payment intent' USING ERRCODE = 'check_violation';
    END IF;
    RETURN NULL;
END;
$$;

CREATE CONSTRAINT TRIGGER payment_amount_matches_intent
    AFTER INSERT OR UPDATE OF amount_krw, intent_id ON payment
    DEFERRABLE INITIALLY DEFERRED
    FOR EACH ROW EXECUTE FUNCTION payment_amount_matches_intent();

-- Raw webhook store. Dedupe key: transmissionId if the Toss header is confirmed, else
-- paymentKey|status|createdAt (ADR-004 fallback). SOLAPI delivery reports reuse this table.
CREATE TABLE webhook_inbox (
    id               UUID        PRIMARY KEY,
    provider         TEXT        NOT NULL CHECK (provider IN ('TOSS','SOLAPI')),
    dedupe_key       TEXT        NOT NULL,
    event_type       TEXT        NOT NULL,
    raw_body         BYTEA       NOT NULL,
    signature_ok     BOOLEAN     NOT NULL,
    received_at      TIMESTAMPTZ NOT NULL DEFAULT now(),
    processed_at     TIMESTAMPTZ,
    UNIQUE (provider, dedupe_key)
);
CREATE INDEX webhook_inbox_received ON webhook_inbox (received_at);   -- 90-day purge (§10.7)

-- Stored responses for money POSTs. Retention >= 15 days (Toss key lifetime); 30 days here.
CREATE TABLE idempotency_key (
    principal_id     BIGINT      NOT NULL REFERENCES users(id),
    key              TEXT        NOT NULL CHECK (char_length(key) BETWEEN 1 AND 255),
    request_hash     TEXT        NOT NULL,                             -- sha-256 hex of canonical body
    status           TEXT        NOT NULL CHECK (status IN ('IN_PROGRESS','DONE')),
    response_status  INT,
    response_body    JSONB,
    created_at       TIMESTAMPTZ NOT NULL DEFAULT now(),
    expires_at       TIMESTAMPTZ NOT NULL DEFAULT now() + INTERVAL '30 days',
    PRIMARY KEY (principal_id, key),
    CHECK (status <> 'DONE' OR response_status IS NOT NULL)
);
CREATE INDEX idempotency_key_expiry ON idempotency_key (expires_at);

INSERT INTO permission (code, description) VALUES
    ('payment:confirm', 'Confirm own payment intent after Toss checkout');
INSERT INTO role_permission (role, permission) VALUES
    ('CUSTOMER', 'payment:confirm');
