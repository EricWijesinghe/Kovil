-- Sold-out cancellations per seller group (spec 2.13). The 30-day sold-out rate is computed from this table.
CREATE TABLE seller_sold_out_event (
    id              BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    seller_user_id  BIGINT      NOT NULL REFERENCES users(id),
    seller_order_id UUID        NOT NULL UNIQUE REFERENCES seller_orders(id),
    reason_code     TEXT        NOT NULL CHECK (reason_code IN ('OUT_OF_STOCK','RESTOCK_DELAY','DEFECT_FOUND','OTHER')),
    created_at      TIMESTAMPTZ NOT NULL DEFAULT now()
);
CREATE INDEX seller_sold_out_event_seller_idx ON seller_sold_out_event (seller_user_id, created_at DESC);
