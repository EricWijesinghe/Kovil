-- Admin takedown of a live product: coded reason (memo goes in review_note) and the time it was taken down.
ALTER TABLE products
    ADD COLUMN takedown_reason TEXT
        CHECK (takedown_reason IN ('FALSE_CLAIM','MISSING_LABEL','PROHIBITED_ITEM','IMAGE_THEFT','PRICING_ERROR','OTHER')),
    ADD COLUMN taken_down_at TIMESTAMPTZ;
