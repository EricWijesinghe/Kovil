-- Buyer cancel request after the seller confirmed the order (spec C-47, S-24). One open row per order.
CREATE TABLE order_cancel_request (
    order_id     UUID        PRIMARY KEY REFERENCES orders(id),
    reason_code  TEXT        NOT NULL,
    status       TEXT        NOT NULL CHECK (status IN ('PENDING','APPROVED','REJECTED')),
    requested_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    resolved_at  TIMESTAMPTZ
);
