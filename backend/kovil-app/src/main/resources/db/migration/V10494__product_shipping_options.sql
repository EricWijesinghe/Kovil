-- Registration step 1: per-product 발송 기한 (can only extend the 2-business-day default) and
-- 배송비. NULL means the store default from seller_store_settings.
ALTER TABLE products
    ADD COLUMN ship_due_days    SMALLINT CHECK (ship_due_days BETWEEN 2 AND 7),
    ADD COLUMN shipping_fee_krw INTEGER  CHECK (shipping_fee_krw BETWEEN 0 AND 100000);
