-- S-05 ship-by deadline (발송 기한): business days after payment, default 2 (prototype s-store).
ALTER TABLE seller_store_settings
    ADD COLUMN dispatch_deadline_days SMALLINT NOT NULL DEFAULT 2
        CHECK (dispatch_deadline_days BETWEEN 1 AND 7);
