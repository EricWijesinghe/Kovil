-- V26 cumulative partial refunds. payment.refunded_krw is the running total; payment_refund
-- records one row per refund key (Toss Idempotency-Key) so a replayed event never refunds twice.
SET lock_timeout = '3s';

ALTER TABLE payment
    ADD COLUMN refunded_krw BIGINT NOT NULL DEFAULT 0
        CHECK (refunded_krw >= 0 AND refunded_krw <= amount_krw);

CREATE TABLE payment_refund (
    id          UUID        PRIMARY KEY,                       -- refund key, UUIDv7
    payment_id  UUID        NOT NULL REFERENCES payment(id),
    amount_krw  BIGINT      NOT NULL CHECK (amount_krw > 0),
    created_at  TIMESTAMPTZ NOT NULL DEFAULT now()
);
CREATE INDEX payment_refund_payment ON payment_refund (payment_id);
