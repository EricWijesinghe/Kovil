SET lock_timeout = '3s';

-- Buyer cancel after seller confirm (PREPARING) is a request the seller approves or rejects.
CREATE TABLE order_cancel_request (
    id           UUID        PRIMARY KEY,
    order_id     UUID        NOT NULL REFERENCES orders(id),
    buyer_id     BIGINT      NOT NULL REFERENCES users(id),
    reason_code  TEXT        NOT NULL,
    status       TEXT        NOT NULL CHECK (status IN ('PENDING','APPROVED','REJECTED')),
    requested_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    decided_at   TIMESTAMPTZ
);

CREATE UNIQUE INDEX order_cancel_request_one_pending ON order_cancel_request (order_id)
    WHERE status = 'PENDING';

-- Sold-out cancel extends the buyer's coupon by 7 days (C-50). NULL means the coupon's own ends_at.
ALTER TABLE promo_wallet ADD COLUMN valid_until TIMESTAMPTZ;
