-- source_url identifies the original image a saved translation was made from, so an unchanged image
-- reuses its saved result instead of being translated again. SKIPPED = seller chose not to translate.
ALTER TABLE product_image_translation
    ADD COLUMN source_url TEXT,
    DROP CONSTRAINT product_image_translation_status_check,
    ADD CONSTRAINT product_image_translation_status_check
        CHECK (status IN ('TRANSLATED','UNAVAILABLE','SKIPPED'));
