-- S-09: seller-edited translated text wins over machine translation. Shape: {"en":{"title":true}}.
ALTER TABLE products ADD COLUMN translation_edited JSONB NOT NULL DEFAULT '{}'::jsonb;

-- S-08: standard colour code a free colour name is linked to. NULL on rows written before the link.
ALTER TABLE product_variant ADD COLUMN color_standard TEXT;
