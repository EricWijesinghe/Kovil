-- V70: newcomer kit (F15-04). Food, daily goods and home essentials trees, per-category attribute
-- schemas (식품 표시사항 fields), needs-based hub, and bundles over component SKUs.
-- Bundle stock is derived (min over components), never stored; holds expand to component SKUs.
SET lock_timeout = '3s';

INSERT INTO categories (public_id, parent_id, slug, names, icon, sort)
SELECT gen_random_uuid(), NULL, v.slug, v.names::jsonb, 'basket', v.sort
FROM (VALUES
    ('food',            '{"en":"Food","ko":"식품"}',            10),
    ('daily-goods',     '{"en":"Daily goods","ko":"생활용품"}',  11),
    ('home-essentials', '{"en":"Home essentials","ko":"생활 필수품"}', 12)
) AS v(slug, names, sort)
ON CONFLICT (slug) DO NOTHING;

INSERT INTO categories (public_id, parent_id, slug, names, icon, sort)
SELECT gen_random_uuid(), p.id, v.slug, v.names::jsonb, 'basket', v.sort
FROM (VALUES
    ('food',            'food-pantry',      '{"en":"Pantry","ko":"식료품"}',          1),
    ('food',            'food-instant',     '{"en":"Instant and ready meals","ko":"즉석식품"}', 2),
    ('food',            'food-fresh',       '{"en":"Fresh","ko":"신선식품"}',          3),
    ('daily-goods',     'daily-laundry',    '{"en":"Laundry","ko":"세탁용품"}',        1),
    ('daily-goods',     'daily-hygiene',    '{"en":"Hygiene","ko":"위생용품"}',        2),
    ('home-essentials', 'home-kitchenware', '{"en":"Kitchenware","ko":"주방용품"}',    1),
    ('home-essentials', 'home-bath',        '{"en":"Bath","ko":"욕실용품"}',            2)
) AS v(parent_slug, slug, names, sort)
JOIN categories p ON p.slug = v.parent_slug
ON CONFLICT (slug) DO NOTHING;

-- Attribute schema per root category; children inherit through the category tree.
CREATE TABLE product_attr_schema (
    category_id BIGINT  NOT NULL REFERENCES categories(id) ON DELETE CASCADE,
    attr_key    TEXT    NOT NULL CHECK (attr_key ~ '^[a-z][a-z_]{1,39}$'),
    label       JSONB   NOT NULL,
    value_type  TEXT    NOT NULL CHECK (value_type IN ('TEXT','DATE','BOOL','ENUM','TEXT_LIST','COUNTRY')),
    enum_values TEXT[]  NOT NULL DEFAULT '{}',
    required    BOOLEAN NOT NULL DEFAULT false,
    legal_basis TEXT,
    PRIMARY KEY (category_id, attr_key),
    CHECK (value_type <> 'ENUM' OR cardinality(enum_values) > 0)
);

-- Food labelling fields (식품 등의 표시기준). Required fields must be present before listing.
INSERT INTO product_attr_schema (category_id, attr_key, label, value_type, enum_values, required, legal_basis)
SELECT c.id, v.attr_key, v.label::jsonb, v.value_type, v.enum_values::text[], v.required, v.legal_basis
FROM categories c
JOIN (VALUES
    ('food', 'expiry_date',   '{"en":"Best-before or expiry date","ko":"소비기한 또는 유통기한"}', 'DATE',       '{}',                                  true,  '식품 등의 표시기준 (소비기한)'),
    ('food', 'storage',       '{"en":"Storage condition","ko":"보관 방법"}',                     'ENUM',       '{ambient,refrigerated,frozen}',      true,  '식품 등의 표시기준'),
    ('food', 'origin_country','{"en":"Country of origin","ko":"원산지"}',                         'COUNTRY',    '{}',                                  true,  '식품 등의 표시기준 (원산지)'),
    ('food', 'ingredients',   '{"en":"Ingredients","ko":"원재료명"}',                             'TEXT',       '{}',                                  true,  '식품 등의 표시기준'),
    ('food', 'net_weight',    '{"en":"Net content","ko":"내용량"}',                               'TEXT',       '{}',                                  true,  '식품 등의 표시기준'),
    ('food', 'manufacturer',  '{"en":"Manufacturer or importer","ko":"제조사 또는 수입사"}',       'TEXT',       '{}',                                  true,  '식품 등의 표시기준'),
    ('food', 'allergens',     '{"en":"Allergens (empty list means none)","ko":"알레르기 유발 원료"}', 'TEXT_LIST', '{}',                                  true,  '식품 등의 표시기준 (알레르기 유발물질)'),
    ('food', 'halal',         '{"en":"Halal certified","ko":"할랄 인증"}',                        'BOOL',       '{}',                                  false, NULL),
    ('food', 'vegetarian',    '{"en":"Vegetarian","ko":"채식"}',                                  'BOOL',       '{}',                                  false, NULL),
    ('daily-goods',     'manufacturer', '{"en":"Manufacturer or importer","ko":"제조사 또는 수입사"}', 'TEXT',   '{}', true,  '제품 표시 기준'),
    ('daily-goods',     'origin_country','{"en":"Country of origin","ko":"원산지"}',                 'COUNTRY',    '{}', true,  '제품 표시 기준'),
    ('daily-goods',     'net_weight',   '{"en":"Net content","ko":"내용량"}',                       'TEXT',       '{}', true,  '제품 표시 기준'),
    ('daily-goods',     'material',     '{"en":"Material","ko":"재질"}',                            'TEXT',       '{}', false, NULL),
    ('home-essentials', 'manufacturer', '{"en":"Manufacturer or importer","ko":"제조사 또는 수입사"}', 'TEXT',   '{}', true,  '제품 표시 기준'),
    ('home-essentials', 'origin_country','{"en":"Country of origin","ko":"원산지"}',                 'COUNTRY',    '{}', true,  '제품 표시 기준'),
    ('home-essentials', 'material',     '{"en":"Material","ko":"재질"}',                            'TEXT',       '{}', false, NULL)
) AS v(root_slug, attr_key, label, value_type, enum_values, required, legal_basis)
  ON c.slug = v.root_slug;

-- Needs-based hub. A need maps to categories; bundles opt into one need.
CREATE TABLE newcomer_need (
    slug  TEXT  PRIMARY KEY CHECK (slug ~ '^[a-z][a-z-]{1,40}$'),
    names JSONB NOT NULL,
    sort  INT   NOT NULL DEFAULT 0
);
CREATE TABLE newcomer_need_category (
    need_slug   TEXT   NOT NULL REFERENCES newcomer_need(slug) ON DELETE CASCADE,
    category_id BIGINT NOT NULL REFERENCES categories(id) ON DELETE CASCADE,
    PRIMARY KEY (need_slug, category_id)
);

INSERT INTO newcomer_need (slug, names, sort) VALUES
    ('first-week', '{"en":"First week","ko":"첫 일주일"}', 1),
    ('kitchen',    '{"en":"Kitchen","ko":"주방"}',          2),
    ('bathroom',   '{"en":"Bathroom","ko":"욕실"}',         3),
    ('sim-bank',   '{"en":"SIM and bank","ko":"유심·은행"}', 4);

-- sim-bank has no categories: USIM and eSIM partner listings are pending legal review (F15-05).
INSERT INTO newcomer_need_category (need_slug, category_id)
SELECT v.need, c.id
FROM (VALUES
    ('first-week', 'food-instant'),
    ('first-week', 'daily-hygiene'),
    ('kitchen',    'home-kitchenware'),
    ('kitchen',    'food-pantry'),
    ('bathroom',   'home-bath'),
    ('bathroom',   'daily-hygiene'),
    ('bathroom',   'daily-laundry')
) AS v(need, cat)
JOIN categories c ON c.slug = v.cat;

-- Bundle: a seller's kit. Price is the kit price; stock is derived from components at read time.
CREATE TABLE bundle (
    id          BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    public_id   UUID        NOT NULL DEFAULT gen_random_uuid() UNIQUE,
    seller_id   BIGINT      NOT NULL REFERENCES users(id),
    need_slug   TEXT        REFERENCES newcomer_need(slug),
    title       TEXT        NOT NULL CHECK (length(title) BETWEEN 1 AND 200),
    price_krw   BIGINT      NOT NULL CHECK (price_krw > 0),
    status      TEXT        NOT NULL DEFAULT 'DRAFT' CHECK (status IN ('DRAFT','LIVE','PAUSED')),
    created_at  TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at  TIMESTAMPTZ NOT NULL DEFAULT now()
);
CREATE INDEX bundle_need_live ON bundle (need_slug) WHERE status = 'LIVE';
CREATE INDEX bundle_seller ON bundle (seller_id);

CREATE TABLE bundle_component (
    bundle_id BIGINT NOT NULL REFERENCES bundle(id) ON DELETE CASCADE,
    sku_id    BIGINT NOT NULL REFERENCES product_variant(id),
    qty       INT    NOT NULL CHECK (qty BETWEEN 1 AND 99),
    PRIMARY KEY (bundle_id, sku_id)
);

INSERT INTO permission (code, description) VALUES
    ('seller:bundle:write', 'Create, publish and pause own newcomer bundles')
ON CONFLICT (code) DO NOTHING;
INSERT INTO role_permission (role, permission) VALUES
    ('SELLER', 'seller:bundle:write')
ON CONFLICT DO NOTHING;
