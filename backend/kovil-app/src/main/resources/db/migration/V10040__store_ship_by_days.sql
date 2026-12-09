-- Store ship-by deadline in business days after payment (S-05, prototype s-store "발송 기한").

ALTER TABLE seller_store_settings
    ADD COLUMN ship_by_business_days INT NOT NULL DEFAULT 2
    CHECK (ship_by_business_days BETWEEN 1 AND 5);
