-- S-05: shipping deadline in business days after payment confirmation (default 2).
ALTER TABLE seller_store_settings
    ADD COLUMN ship_by_business_days INT NOT NULL DEFAULT 2
        CHECK (ship_by_business_days BETWEEN 1 AND 7);
