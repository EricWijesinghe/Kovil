-- Refund outbox: a refund row is reserved in the caller's transaction, the PG call runs after commit,
-- and the row is finalized in its own transaction. Rows stuck in PENDING are picked up by the reconciler.
ALTER TABLE payment_refund
    ADD COLUMN status      TEXT        NOT NULL DEFAULT 'DONE' CHECK (status IN ('PENDING','DONE','FAILED')),
    ADD COLUMN reason      TEXT,
    ADD COLUMN lease_until TIMESTAMPTZ,
    ADD COLUMN settled_at  TIMESTAMPTZ;
CREATE INDEX payment_refund_pending ON payment_refund (created_at) WHERE status = 'PENDING';
