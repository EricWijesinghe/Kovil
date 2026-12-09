-- Cancel request after the seller starts preparing (C-47). One open request per order; the seller
-- approves (refund) or rejects it. Resolved rows stay for the buyer's status screen.
SET lock_timeout = '3s';

CREATE TABLE order_cancel_request (
    id               UUID        PRIMARY KEY,
    order_id         UUID        NOT NULL REFERENCES orders(id),
    buyer_id         BIGINT      NOT NULL REFERENCES users(id),
    reason_code      TEXT        NOT NULL CHECK (reason_code ~ '^[A-Z_]{1,40}$'),
    status           TEXT        NOT NULL CHECK (status IN ('REQUESTED','APPROVED','REJECTED')),
    response_reason  TEXT        CHECK (response_reason IN ('SELLER_APPROVED','SELLER_REJECTED','ALREADY_SHIPPED')),
    requested_at     TIMESTAMPTZ NOT NULL DEFAULT now(),
    responded_at     TIMESTAMPTZ,
    CHECK ((status = 'REQUESTED') = (responded_at IS NULL))
);
CREATE UNIQUE INDEX order_cancel_request_open ON order_cancel_request (order_id) WHERE status = 'REQUESTED';
CREATE INDEX order_cancel_request_order ON order_cancel_request (order_id, requested_at DESC);
