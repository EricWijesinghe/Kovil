-- Per-seller buyer shipping fee; orders.shipping_krw already holds the sum over sellers.
ALTER TABLE seller_orders
    ADD COLUMN shipping_krw BIGINT NOT NULL DEFAULT 0 CHECK (shipping_krw >= 0);
