-- V33: points and loyalty (E15 / F15-03). Forward-only.
-- Depends on V1 (users), V11 (orders). 1 point = ₩1, stored as BIGINT points (never negative).
SET lock_timeout = '3s';

-- Order facts captured from PaymentConfirmed; the earn rate and tier spend read from here.
CREATE TABLE loyalty_order_fact (
    order_id    UUID        PRIMARY KEY REFERENCES orders(id),
    buyer_id    BIGINT      NOT NULL REFERENCES users(id),
    amount_krw  BIGINT      NOT NULL CHECK (amount_krw > 0),
    paid_at     TIMESTAMPTZ NOT NULL
);
CREATE INDEX loyalty_order_fact_buyer ON loyalty_order_fact (buyer_id, paid_at);

-- Balance cache and tier. balance always equals the sum of open lots (same transaction).
CREATE TABLE points_account (
    user_id     BIGINT      PRIMARY KEY REFERENCES users(id),
    balance     BIGINT      NOT NULL DEFAULT 0 CHECK (balance >= 0),
    tier        TEXT        NOT NULL DEFAULT 'BRONZE' CHECK (tier IN ('BRONZE','SILVER','GOLD')),
    updated_at  TIMESTAMPTZ NOT NULL DEFAULT now()
);

-- One journal per business event. (user_id, kind, source_key) makes every posting idempotent.
CREATE TABLE points_journal (
    id          UUID        PRIMARY KEY,                       -- UUIDv7 set by the app
    user_id     BIGINT      NOT NULL REFERENCES users(id),
    kind        TEXT        NOT NULL CHECK (kind IN
                  ('EARN_PURCHASE','EARN_CHECKIN','EARN_REFERRAL','SPEND_CHECKOUT','EXPIRE')),
    source_key  TEXT        NOT NULL CHECK (char_length(source_key) BETWEEN 1 AND 200),
    points      BIGINT      NOT NULL CHECK (points > 0),
    created_at  TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT points_journal_source_uq UNIQUE (user_id, kind, source_key)
);
CREATE INDEX points_journal_user ON points_journal (user_id, created_at DESC);

-- Double entry: MEMBER leg is the holder's balance change, LIABILITY is the platform obligation.
CREATE TABLE points_entry (
    id          UUID        PRIMARY KEY,
    journal_id  UUID        NOT NULL REFERENCES points_journal(id),
    account     TEXT        NOT NULL CHECK (account IN ('MEMBER','LIABILITY')),
    points      BIGINT      NOT NULL CHECK (points <> 0)
);
CREATE INDEX points_entry_journal ON points_entry (journal_id);

-- Earn lots for FIFO spend and 12-month expiry. remaining drops as points are spent or expire.
CREATE TABLE points_lot (
    id          UUID        PRIMARY KEY,
    user_id     BIGINT      NOT NULL REFERENCES users(id),
    journal_id  UUID        NOT NULL UNIQUE REFERENCES points_journal(id),
    remaining   BIGINT      NOT NULL CHECK (remaining >= 0),
    expires_at  TIMESTAMPTZ NOT NULL
);
CREATE INDEX points_lot_fifo ON points_lot (user_id, expires_at, id) WHERE remaining > 0;
CREATE INDEX points_lot_expiry ON points_lot (expires_at) WHERE remaining > 0;

-- Every journal must net to zero across its entries. Deferred so all legs can be inserted first.
CREATE FUNCTION points_journal_balanced() RETURNS trigger
LANGUAGE plpgsql AS $$
BEGIN
    IF (SELECT COALESCE(SUM(points), 0) FROM points_entry WHERE journal_id = NEW.journal_id) <> 0 THEN
        RAISE EXCEPTION 'points journal % does not balance', NEW.journal_id;
    END IF;
    RETURN NULL;
END
$$;

CREATE CONSTRAINT TRIGGER points_entry_balanced
    AFTER INSERT ON points_entry
    DEFERRABLE INITIALLY DEFERRED
    FOR EACH ROW EXECUTE FUNCTION points_journal_balanced();

-- Permissions for the points endpoints (ADR-018). Idempotent.
INSERT INTO permission (code, description) VALUES
    ('points:read',    'Read own points balance and history'),
    ('points:checkin', 'Claim the daily check-in points reward')
ON CONFLICT (code) DO NOTHING;

INSERT INTO role_permission (role, permission) VALUES
    ('CUSTOMER', 'points:read'),
    ('CUSTOMER', 'points:checkin'),
    ('SELLER',   'points:read'),
    ('SELLER',   'points:checkin')
ON CONFLICT (role, permission) DO NOTHING;

INSERT INTO role_permission (role, permission)
SELECT 'DEVELOPER', code FROM permission WHERE code LIKE 'points:%'
ON CONFLICT (role, permission) DO NOTHING;
