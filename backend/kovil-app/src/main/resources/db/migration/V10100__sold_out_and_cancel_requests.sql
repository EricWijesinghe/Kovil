-- Seller sold-out cancels (S-23) and buyer cancel requests after preparation starts (S-24).
-- sold_out_event feeds the 30-day sold-out rate; order_cancel_request is decided by the seller.
CREATE TABLE sold_out_event (
    id              UUID        PRIMARY KEY,
    seller_order_id UUID        NOT NULL REFERENCES seller_orders(id),
    seller_id       BIGINT      NOT NULL REFERENCES users(id),
    reason_code     TEXT        NOT NULL CHECK (reason_code IN ('OUT_OF_STOCK', 'RESTOCK_DELAYED', 'DEFECT_FOUND', 'OTHER')),
    created_at      TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE INDEX sold_out_event_seller_idx ON sold_out_event (seller_id, created_at DESC);

CREATE TABLE order_cancel_request (
    id              UUID        PRIMARY KEY,
    order_id        UUID        NOT NULL REFERENCES orders(id),
    seller_order_id UUID        NOT NULL REFERENCES seller_orders(id),
    seller_id       BIGINT      NOT NULL REFERENCES users(id),
    reason_code     TEXT        NOT NULL CHECK (reason_code ~ '^[A-Z_]{1,40}$'),
    status          TEXT        NOT NULL DEFAULT 'PENDING' CHECK (status IN ('PENDING', 'APPROVED', 'REJECTED')),
    carrier_code    TEXT,
    tracking_no     TEXT,
    created_at      TIMESTAMPTZ NOT NULL DEFAULT now(),
    decided_at      TIMESTAMPTZ,
    CHECK (status <> 'REJECTED' OR (carrier_code IS NOT NULL AND tracking_no IS NOT NULL))
);

-- One open request per seller group; decided requests stay as history.
CREATE UNIQUE INDEX order_cancel_request_open_idx ON order_cancel_request (seller_order_id) WHERE status = 'PENDING';
CREATE INDEX order_cancel_request_seller_idx ON order_cancel_request (seller_id, status, created_at DESC);
