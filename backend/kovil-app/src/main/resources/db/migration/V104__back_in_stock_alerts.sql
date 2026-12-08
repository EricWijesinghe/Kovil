-- Buyer asks to hear when a sold-out product is back. One row per buyer and product; the
-- listener deletes the rows it notifies, so an alert fires once.
CREATE TABLE stock_alert (
    user_id     BIGINT      NOT NULL REFERENCES users(id),
    product_id  BIGINT      NOT NULL REFERENCES products(id) ON DELETE CASCADE,
    created_at  TIMESTAMPTZ NOT NULL DEFAULT now(),
    PRIMARY KEY (user_id, product_id)
);
CREATE INDEX stock_alert_product ON stock_alert (product_id);
