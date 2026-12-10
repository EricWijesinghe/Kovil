-- V10352: cosmetics full ingredients (C-27). The beauty labelling rows come from V10060; full ingredient
-- lists run past the 500-char TEXT cap, so they move to their own LONG_TEXT type.
SET lock_timeout = '3s';

ALTER TABLE product_attr_schema DROP CONSTRAINT product_attr_schema_value_type_check;
ALTER TABLE product_attr_schema ADD CONSTRAINT product_attr_schema_value_type_check
    CHECK (value_type IN ('TEXT', 'LONG_TEXT', 'DATE', 'BOOL', 'ENUM', 'TEXT_LIST', 'COUNTRY'));

UPDATE product_attr_schema s SET value_type = 'LONG_TEXT'
FROM categories c
WHERE s.category_id = c.id AND c.slug = 'beauty' AND s.attr_key = 'ingredients';
