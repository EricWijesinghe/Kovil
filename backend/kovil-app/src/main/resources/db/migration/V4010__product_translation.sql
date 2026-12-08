-- Text translations live in products.translations (read by coalesce in the catalog queries).
-- Image translations: one row per product image and locale. translated_url NULL = no translated image.
CREATE TABLE product_image_translation (
    image_id       BIGINT      NOT NULL REFERENCES product_images(id) ON DELETE CASCADE,
    lang           TEXT        NOT NULL CHECK (lang IN ('en','ko')),
    translated_url TEXT,
    status         TEXT        NOT NULL CHECK (status IN ('TRANSLATED','UNAVAILABLE')),
    updated_at     TIMESTAMPTZ NOT NULL DEFAULT now(),
    PRIMARY KEY (image_id, lang)
);
