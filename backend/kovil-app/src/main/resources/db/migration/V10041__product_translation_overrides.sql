-- Seller-edited English text (S-09). Keyed lang -> field -> text; the auto translator skips these fields.

ALTER TABLE products
    ADD COLUMN translation_overrides JSONB NOT NULL DEFAULT '{}'::jsonb;
