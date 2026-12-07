-- V9 seller + catalog (expand phase, ADR-003 / ADR-039). Baseline V1-V6 untouched.
-- Expand/contract: new columns are nullable or defaulted so old rows stay valid. Plaintext
-- seller_profiles.biz_reg_no and products.stock are dropped in a later contract release.
-- Keys: BIGINT stays internal; every API-facing row gets public_id UUID (allocation doc §1, option a).
-- flyway:executeInTransaction=false  (CREATE INDEX CONCURRENTLY below must run outside a transaction)
SET lock_timeout = '3s';

CREATE EXTENSION IF NOT EXISTS pg_trgm;

-- ---------- seller ----------
ALTER TABLE seller_profiles
    ADD COLUMN public_id        UUID,
    ADD COLUMN business_type    TEXT CHECK (business_type IN ('INDIVIDUAL','CORP')),
    ADD COLUMN reg_no_enc       BYTEA,                  -- 사업자등록번호, AES-256-GCM envelope
    ADD COLUMN reg_no_bidx      TEXT,                   -- HMAC blind index, duplicate-registration lookup
    ADD COLUMN sales_reg_no_enc BYTEA,                  -- 통신판매업 신고번호
    ADD COLUMN representative_enc BYTEA,                 -- 대표자, sealed per field (ADR-039)
    ADD COLUMN contact_enc      BYTEA,
    ADD COLUMN road_enc         BYTEA,
    ADD COLUMN detail_enc       BYTEA,
    ADD COLUMN postal_enc       BYTEA,
    ADD COLUMN kyc_status       TEXT NOT NULL DEFAULT 'NONE'
                                CHECK (kyc_status IN ('NONE','L1','PENDING_L2','L2_APPROVED','L2_REJECTED')),
    ADD COLUMN tier             TEXT NOT NULL DEFAULT 'L0' CHECK (tier IN ('L0','L1','L2')),
    ADD COLUMN payout_status    TEXT NOT NULL DEFAULT 'APPROVAL_REQUIRED'
                                CHECK (payout_status IN ('APPROVAL_REQUIRED','PARTIALLY_APPROVED','APPROVED')),
    ADD COLUMN approved_at      TIMESTAMPTZ;
UPDATE seller_profiles SET public_id = gen_random_uuid() WHERE public_id IS NULL;
ALTER TABLE seller_profiles ALTER COLUMN public_id SET NOT NULL;
ALTER TABLE seller_profiles ADD CONSTRAINT seller_profiles_public_id_key UNIQUE (public_id);
CREATE UNIQUE INDEX seller_profiles_reg_no_bidx ON seller_profiles (reg_no_bidx) WHERE reg_no_bidx IS NOT NULL;

CREATE TABLE seller_application (
    id            BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    public_id     UUID        NOT NULL UNIQUE,
    user_id       BIGINT      NOT NULL REFERENCES users(id),
    status        TEXT        NOT NULL DEFAULT 'REQUESTED'
                  CHECK (status IN ('REQUESTED','VERIFYING','APPROVED','REJECTED')),
    display_name  TEXT        NOT NULL,
    business_type TEXT        NOT NULL CHECK (business_type IN ('INDIVIDUAL','CORP')),
    reg_no_enc    BYTEA       NOT NULL,
    reg_no_bidx   TEXT        NOT NULL,
    sales_reg_no_enc BYTEA,
    representative_enc BYTEA  NOT NULL,
    contact_enc   BYTEA       NOT NULL,
    road_enc      BYTEA       NOT NULL,
    detail_enc    BYTEA,
    postal_enc    BYTEA       NOT NULL,
    review_note   TEXT,
    reviewed_by   BIGINT REFERENCES users(id),
    submitted_at  TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at    TIMESTAMPTZ NOT NULL DEFAULT now()
);
-- One open application per user (REQUESTED or VERIFYING).
CREATE UNIQUE INDEX seller_application_open_per_user ON seller_application (user_id)
    WHERE status IN ('REQUESTED','VERIFYING');
CREATE INDEX seller_application_queue ON seller_application (submitted_at, id)
    WHERE status IN ('REQUESTED','VERIFYING');
CREATE INDEX seller_application_user ON seller_application (user_id, id DESC);

-- ---------- catalog ----------
ALTER TABLE categories ADD COLUMN public_id UUID;
UPDATE categories SET public_id = gen_random_uuid() WHERE public_id IS NULL;
ALTER TABLE categories ALTER COLUMN public_id SET NOT NULL;
ALTER TABLE categories ADD CONSTRAINT categories_public_id_key UNIQUE (public_id);

-- Clothing-first tree (ADR-030 scope): children of the 'clothes' root.
INSERT INTO categories (public_id, parent_id, slug, names, icon, sort)
SELECT gen_random_uuid(), p.id, v.slug, v.names::jsonb, v.icon, v.sort
FROM categories p
CROSS JOIN (VALUES
    ('tops',        '{"en":"Tops","ko":"상의"}',        'shirt',    1),
    ('bottoms',     '{"en":"Bottoms","ko":"하의"}',     'shirt',    2),
    ('outer',       '{"en":"Outerwear","ko":"아우터"}', 'shirt',    3),
    ('dresses',     '{"en":"Dresses","ko":"원피스"}',   'shirt',    4),
    ('shoes',       '{"en":"Shoes","ko":"신발"}',       'shirt',    5),
    ('bags',        '{"en":"Bags","ko":"가방"}',        'shirt',    6),
    ('accessories', '{"en":"Accessories","ko":"액세서리"}', 'shirt', 7)
) AS v(slug, names, icon, sort)
WHERE p.slug = 'clothes';

ALTER TABLE products
    ADD COLUMN public_id UUID,
    ADD COLUMN brand     TEXT NOT NULL DEFAULT '',
    ADD COLUMN fit       TEXT NOT NULL DEFAULT 'regular' CHECK (fit IN ('slim','regular','relaxed','oversized')),
    ADD COLUMN version   BIGINT NOT NULL DEFAULT 0;      -- optimistic lock, bumped on every write
-- Separate statement: generated column reads brand, added above.
ALTER TABLE products ADD COLUMN search_doc TSVECTOR GENERATED ALWAYS AS
    (to_tsvector('simple', coalesce(title, '') || ' ' || coalesce(brand, ''))) STORED;
UPDATE products SET public_id = gen_random_uuid() WHERE public_id IS NULL;
ALTER TABLE products ALTER COLUMN public_id SET NOT NULL;
ALTER TABLE products ADD CONSTRAINT products_public_id_key UNIQUE (public_id);
ALTER TABLE products DROP CONSTRAINT products_status_check;
ALTER TABLE products ADD CONSTRAINT products_status_check
    CHECK (status IN ('DRAFT','PENDING_REVIEW','REJECTED','LIVE','PAUSED','DELISTED','TAKEN_DOWN'));

CREATE TABLE product_variant (
    id          BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    public_id   UUID    NOT NULL UNIQUE,
    product_id  BIGINT  NOT NULL REFERENCES products(id) ON DELETE CASCADE,
    size        TEXT    NOT NULL,
    color       TEXT    NOT NULL,
    stock       INT     NOT NULL DEFAULT 0 CHECK (stock >= 0),
    UNIQUE (product_id, size, color)
);

CREATE TABLE size_chart (
    id          BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    product_id  BIGINT  NOT NULL REFERENCES products(id) ON DELETE CASCADE,
    size        TEXT    NOT NULL,
    chest_cm    NUMERIC(5,1) CHECK (chest_cm IS NULL OR chest_cm >= 0),
    waist_cm    NUMERIC(5,1) CHECK (waist_cm IS NULL OR waist_cm >= 0),
    length_cm   NUMERIC(5,1) CHECK (length_cm IS NULL OR length_cm >= 0),
    sort        INT     NOT NULL DEFAULT 0,
    UNIQUE (product_id, size)
);

-- Search: FTS on generated tsvector, trigram for Korean substrings and typos.
CREATE INDEX CONCURRENTLY products_search_fts ON products USING GIN (search_doc);
CREATE INDEX CONCURRENTLY products_title_trgm ON products USING GIN (title gin_trgm_ops);
CREATE INDEX CONCURRENTLY products_brand_trgm ON products USING GIN (brand gin_trgm_ops);
-- Public listing: LIVE rows only, keyset on (created_at, id).
CREATE INDEX CONCURRENTLY products_live_newest ON products (created_at DESC, id DESC) WHERE status = 'LIVE';
CREATE INDEX CONCURRENTLY products_live_category ON products (category_id, created_at DESC, id DESC) WHERE status = 'LIVE';
CREATE INDEX CONCURRENTLY products_live_price ON products (price_krw, id) WHERE status = 'LIVE';
