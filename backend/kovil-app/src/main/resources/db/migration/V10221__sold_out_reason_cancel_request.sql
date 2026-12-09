-- S-23 sold-out cancel: one reason per sold-out order, counted for the seller's sold-out rate (spec 2.13).
CREATE TABLE seller_sold_out (
    order_id    UUID        PRIMARY KEY REFERENCES orders(id),
    seller_id   BIGINT      NOT NULL REFERENCES users(id),
    reason_code TEXT        NOT NULL CHECK (reason_code IN ('STOCK_SHORTAGE', 'RESTOCK_DELAY', 'DEFECTIVE', 'OTHER')),
    created_at  TIMESTAMPTZ NOT NULL DEFAULT now()
);
CREATE INDEX seller_sold_out_seller_idx ON seller_sold_out (seller_id, created_at);

-- S-24 buyer cancel request on a seller group that is already PREPARING. Seller approves (refund) or
-- rejects (only after shipping, with tracking). At most one pending request per seller group.
CREATE TABLE order_cancel_request (
    id              UUID        PRIMARY KEY,
    order_id        UUID        NOT NULL REFERENCES orders(id),
    seller_order_id UUID        NOT NULL REFERENCES seller_orders(id),
    buyer_id        BIGINT      NOT NULL REFERENCES users(id),
    reason_code     TEXT        NOT NULL CHECK (reason_code ~ '^[A-Z_]{1,40}$'),
    status          TEXT        NOT NULL CHECK (status IN ('PENDING', 'APPROVED', 'REJECTED')),
    created_at      TIMESTAMPTZ NOT NULL DEFAULT now(),
    resolved_at     TIMESTAMPTZ
);
CREATE UNIQUE INDEX order_cancel_request_pending_uq ON order_cancel_request (seller_order_id) WHERE status = 'PENDING';
