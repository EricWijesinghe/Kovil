-- V9875: cosmetics labelling attributes (C-27). Beauty tree schema, resolved through ancestors.
-- Full ingredient lists run past the 500-char TEXT cap, so they get their own LONG_TEXT type.
SET lock_timeout = '3s';

ALTER TABLE product_attr_schema DROP CONSTRAINT product_attr_schema_value_type_check;
ALTER TABLE product_attr_schema ADD CONSTRAINT product_attr_schema_value_type_check
    CHECK (value_type IN ('TEXT', 'LONG_TEXT', 'DATE', 'BOOL', 'ENUM', 'TEXT_LIST', 'COUNTRY'));

INSERT INTO product_attr_schema (category_id, attr_key, label, value_type, enum_values, required, legal_basis)
SELECT c.id, v.attr_key, v.label::jsonb, v.value_type, '{}', true, v.legal_basis
FROM categories c
JOIN (VALUES
    ('ingredients',  '{"en":"Full ingredients","ko":"전성분"}',                              'LONG_TEXT', '화장품법 (전성분 표시)'),
    ('expiry_date',  '{"en":"Expiry date","ko":"사용기한"}',                                 'DATE',      '화장품법 (사용기한 표시)'),
    ('manufacturer', '{"en":"Manufacturer or importer","ko":"제조업자 또는 책임판매업자"}', 'TEXT',      '화장품법 (제조업자 표시)')
) AS v(attr_key, label, value_type, legal_basis) ON true
WHERE c.slug = 'beauty'
ON CONFLICT (category_id, attr_key) DO NOTHING;
