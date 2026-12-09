SET lock_timeout = '3s';

-- Wishlist deal rows carry the product photo and the discount rate so the inbox can show both (C-21).
ALTER TABLE notify_inbox
    ADD COLUMN image_url        TEXT,
    ADD COLUMN discount_percent INT CHECK (discount_percent IS NULL OR discount_percent BETWEEN 1 AND 99),
    ADD CONSTRAINT notify_inbox_image_https CHECK (image_url IS NULL OR image_url LIKE 'https://%');
