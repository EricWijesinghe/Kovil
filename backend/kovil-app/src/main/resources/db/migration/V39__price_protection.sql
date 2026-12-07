-- V39: price-protection credit (F07-03). One claim per order line; credit recorded per buyer per month.
-- Forward-only. Credit is recorded here; ledger posting is a follow-up (ledger event_type CHECK is closed).
SET lock_timeout = '3s';

CREATE TABLE price_protection_claim (
    id                     UUID        PRIMARY KEY,                       -- UUIDv7 set by the app
    buyer_id               BIGINT      NOT NULL REFERENCES users(id),
    order_line_id          UUID        NOT NULL REFERENCES order_lines(id),
    paid_unit_price_krw    BIGINT      NOT NULL CHECK (paid_unit_price_krw > 0),
    current_unit_price_krw BIGINT      NOT NULL CHECK (current_unit_price_krw >= 0),
    credit_krw             BIGINT      NOT NULL CHECK (credit_krw > 0),
    created_at             TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT price_protection_line_uq UNIQUE (order_line_id)
);
CREATE INDEX price_protection_buyer_month ON price_protection_claim (buyer_id, created_at);
