-- S-11 display attributes (style, season, audience, body, materials, tags) on every root category.
-- Lists are TEXT_LIST; 'materials' (not 'material') because daily-goods already owns 'material' as TEXT.
INSERT INTO product_attr_schema (category_id, attr_key, label, value_type, enum_values, required, legal_basis)
SELECT c.id, v.attr_key, v.label::jsonb, 'TEXT_LIST', '{}', false, NULL
FROM categories c
CROSS JOIN (VALUES
    ('style',     '{"en":"Style","ko":"스타일"}'),
    ('season',    '{"en":"Season","ko":"계절"}'),
    ('gender',    '{"en":"Target gender","ko":"대상 성별"}'),
    ('age_group', '{"en":"Target age group","ko":"대상 연령대"}'),
    ('body_type', '{"en":"Body type","ko":"체형"}'),
    ('materials', '{"en":"Materials","ko":"소재"}'),
    ('tags',      '{"en":"Search tags","ko":"태그"}')
) AS v(attr_key, label)
WHERE c.parent_id IS NULL
ON CONFLICT (category_id, attr_key) DO NOTHING;

-- S-12 cosmetics mandatory labels (화장품법). Required rows block auto-approval when empty.
INSERT INTO product_attr_schema (category_id, attr_key, label, value_type, enum_values, required, legal_basis)
SELECT c.id, v.attr_key, v.label::jsonb, v.value_type, '{}', v.required, v.legal_basis
FROM categories c
JOIN (VALUES
    ('ingredients',      '{"en":"Full ingredients","ko":"전성분"}',                     'TEXT',      true,  '화장품법 (전성분 표시)'),
    ('expiry_period',    '{"en":"Expiry after opening","ko":"사용기한 (개봉 후)"}',      'TEXT',      true,  '화장품법 (사용기한)'),
    ('manufacturer',     '{"en":"Manufacturer","ko":"제조업자"}',                       'TEXT',      true,  '화장품법 (제조업자)'),
    ('distributor',      '{"en":"Responsible seller","ko":"책임판매업자"}',              'TEXT',      true,  '화장품법 (책임판매업자)'),
    ('volume',           '{"en":"Volume","ko":"용량"}',                                 'TEXT',      true,  '화장품법 (용량)'),
    ('manufacture_info','{"en":"Manufacture date / lot","ko":"제조일 / 제조번호"}',      'TEXT',      false, NULL),
    ('skin_type',        '{"en":"Skin type","ko":"피부 타입"}',                         'TEXT_LIST', false, NULL)
) AS v(attr_key, label, value_type, required, legal_basis)
  ON c.slug = 'beauty';
