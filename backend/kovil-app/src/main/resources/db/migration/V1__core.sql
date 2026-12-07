-- Baseline: users and auth, sellers, catalog with manual review, append-only hash-chained audit log,
-- settings, and the Modulith event publication outbox.
-- Role hierarchy (highest first): DEVELOPER > ADMIN > STAFF > SELLER > CUSTOMER.

CREATE TABLE users (
    id            BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    phone         TEXT        NOT NULL UNIQUE,           -- E.164, e.g. +821012345678
    display_name  TEXT,
    locale        TEXT        NOT NULL DEFAULT 'en',
    role          TEXT        NOT NULL DEFAULT 'CUSTOMER'
                  CHECK (role IN ('DEVELOPER','ADMIN','STAFF','SELLER','CUSTOMER')),
    status        TEXT        NOT NULL DEFAULT 'ACTIVE' CHECK (status IN ('ACTIVE','SUSPENDED','DELETED')),
    marketing_opt_in BOOLEAN  NOT NULL DEFAULT FALSE,
    created_at    TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at    TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE TABLE otp_codes (
    id          BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    phone       TEXT        NOT NULL,
    code_hash   TEXT        NOT NULL,                    -- SHA-256(pepper + phone + code)
    ip          TEXT,
    attempts    INT         NOT NULL DEFAULT 0,
    consumed    BOOLEAN     NOT NULL DEFAULT FALSE,
    expires_at  TIMESTAMPTZ NOT NULL,
    created_at  TIMESTAMPTZ NOT NULL DEFAULT now()
);
CREATE INDEX otp_codes_phone_created ON otp_codes (phone, created_at DESC);
CREATE INDEX otp_codes_ip_created ON otp_codes (ip, created_at DESC);

CREATE TABLE refresh_tokens (
    id          BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    user_id     BIGINT      NOT NULL REFERENCES users(id),
    family      UUID        NOT NULL,
    token_hash  TEXT        NOT NULL UNIQUE,             -- SHA-256 of the opaque token
    revoked     BOOLEAN     NOT NULL DEFAULT FALSE,
    expires_at  TIMESTAMPTZ NOT NULL,
    created_at  TIMESTAMPTZ NOT NULL DEFAULT now()
);
CREATE INDEX refresh_tokens_family ON refresh_tokens (family);

CREATE TABLE seller_profiles (
    user_id        BIGINT PRIMARY KEY REFERENCES users(id),
    shop_name      TEXT        NOT NULL UNIQUE,
    biz_reg_no     TEXT,
    contact_email  TEXT,
    languages      TEXT[]      NOT NULL DEFAULT '{}',
    status         TEXT        NOT NULL DEFAULT 'PENDING' CHECK (status IN ('PENDING','APPROVED','REJECTED','SUSPENDED')),
    review_note    TEXT,
    created_at     TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE TABLE categories (
    id         BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    parent_id  BIGINT REFERENCES categories(id),
    slug       TEXT   NOT NULL UNIQUE,
    names      JSONB  NOT NULL DEFAULT '{}',              -- {"en":"Clothes","ko":"의류",...}
    icon       TEXT,
    sort       INT    NOT NULL DEFAULT 0
);

CREATE TABLE products (
    id              BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    seller_id       BIGINT      NOT NULL REFERENCES users(id),
    category_id     BIGINT      NOT NULL REFERENCES categories(id),
    status          TEXT        NOT NULL DEFAULT 'DRAFT'
                    CHECK (status IN ('DRAFT','PENDING_REVIEW','REJECTED','LIVE','PAUSED','DELISTED')),
    title           TEXT        NOT NULL,
    description     TEXT        NOT NULL DEFAULT '',
    source_locale   TEXT        NOT NULL DEFAULT 'ko',
    translations    JSONB       NOT NULL DEFAULT '{}',    -- {"en":{"title":..,"description":..}}
    price_krw       BIGINT      NOT NULL CHECK (price_krw > 0),
    compare_at_krw  BIGINT      CHECK (compare_at_krw IS NULL OR compare_at_krw >= price_krw),
    stock           INT         NOT NULL DEFAULT 0 CHECK (stock >= 0),
    unit            TEXT,
    origin_country  TEXT,
    attrs           JSONB       NOT NULL DEFAULT '{}',    -- size/colour/halal/veg/expiry...
    review_note     TEXT,
    reviewed_by     BIGINT REFERENCES users(id),
    reviewed_at     TIMESTAMPTZ,
    submitted_at    TIMESTAMPTZ,
    created_at      TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at      TIMESTAMPTZ NOT NULL DEFAULT now()
);
CREATE INDEX products_status_cat ON products (status, category_id);
CREATE INDEX products_seller ON products (seller_id);
CREATE INDEX products_review_queue ON products (submitted_at) WHERE status = 'PENDING_REVIEW';

CREATE TABLE product_images (
    id          BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    product_id  BIGINT NOT NULL REFERENCES products(id) ON DELETE CASCADE,
    url         TEXT   NOT NULL,
    sort        INT    NOT NULL DEFAULT 0
);
CREATE INDEX product_images_product ON product_images (product_id, sort);

-- Audit log: range-partitioned by month (ADR-003). Only the DEFAULT partition exists here; add monthly
-- partitions before production volume arrives (shortcut: no monthly partitions yet, add before launch).
-- row_hash = SHA-256 over prev_hash plus the canonical row, written by the application; prev_hash chains rows.
CREATE TABLE audit_log (
    id          BIGINT GENERATED ALWAYS AS IDENTITY,
    actor_id    BIGINT,
    action      TEXT        NOT NULL,
    target      TEXT,
    detail      JSONB       NOT NULL DEFAULT '{}',
    ip          TEXT,
    created_at  TIMESTAMPTZ NOT NULL DEFAULT now(),
    prev_hash   TEXT        CHECK (prev_hash ~ '^[0-9a-f]{64}$'),   -- NULL only for the first row in the chain
    row_hash    TEXT        NOT NULL CHECK (row_hash ~ '^[0-9a-f]{64}$'),
    PRIMARY KEY (id, created_at)
) PARTITION BY RANGE (created_at);
CREATE TABLE audit_log_default PARTITION OF audit_log DEFAULT;
CREATE INDEX audit_log_created ON audit_log (created_at DESC);

-- Append-only: nobody (not even ADMIN through the API) rewrites history.
CREATE FUNCTION audit_log_immutable() RETURNS trigger LANGUAGE plpgsql AS $$
BEGIN RAISE EXCEPTION 'audit_log is append-only'; END $$;
CREATE TRIGGER audit_log_no_update BEFORE UPDATE OR DELETE ON audit_log
    FOR EACH ROW EXECUTE FUNCTION audit_log_immutable();

CREATE TABLE system_settings (
    key         TEXT PRIMARY KEY,
    value       JSONB       NOT NULL,
    critical    BOOLEAN     NOT NULL DEFAULT FALSE,     -- critical = DEVELOPER-only
    updated_by  BIGINT REFERENCES users(id),
    updated_at  TIMESTAMPTZ NOT NULL DEFAULT now()
);

INSERT INTO system_settings (key, value, critical) VALUES
    ('payments.enabled',       'true',  TRUE),
    ('sms.enabled',            'true',  TRUE),
    ('signup.enabled',         'true',  TRUE),
    ('review.autoApprove',     'false', TRUE),
    ('otp.maxPerHour',         '5',     TRUE),
    ('home.heroMessage',       '"Everything you need, at village prices."', FALSE),
    ('refund.staffLimitKrw',   '50000', FALSE);

INSERT INTO categories (slug, names, icon, sort) VALUES
    ('clothes',     '{"en":"Clothes","ko":"의류"}',            'shirt',      1),
    ('food',        '{"en":"Food & Groceries","ko":"식품"}',    'basket',     2),
    ('world-food',  '{"en":"Taste of Home","ko":"세계 식품"}',   'globe',      3),
    ('usim',        '{"en":"USIM & Mobile","ko":"유심·모바일"}', 'cellular',   4),
    ('home',        '{"en":"Home & Kitchen","ko":"생활·주방"}',  'home',       5),
    ('beauty',      '{"en":"Beauty & Care","ko":"뷰티·케어"}',   'sparkles',   6),
    ('electronics', '{"en":"Electronics","ko":"전자기기"}',      'hardware-chip', 7),
    ('starter-kit', '{"en":"Newcomer Kits","ko":"입국 키트"}',   'gift',       8),
    ('work',        '{"en":"Workwear & Safety","ko":"작업복·안전"}', 'construct', 9),
    ('study',       '{"en":"Study & Office","ko":"학용품"}',     'school',     10);

-- Spring Modulith JDBC event publication registry (schema from spring-modulith-events-jdbc 2.2, PostgreSQL).
CREATE TABLE event_publication (
    id                     UUID NOT NULL,
    listener_id            TEXT NOT NULL,
    event_type             TEXT NOT NULL,
    serialized_event       TEXT NOT NULL,
    publication_date       TIMESTAMP WITH TIME ZONE NOT NULL,
    completion_date        TIMESTAMP WITH TIME ZONE,
    status                 TEXT,
    completion_attempts    INT,
    last_resubmission_date TIMESTAMP WITH TIME ZONE,
    PRIMARY KEY (id)
);
CREATE INDEX event_publication_serialized_event_hash_idx ON event_publication USING hash (serialized_event);
CREATE INDEX event_publication_by_completion_date_idx ON event_publication (completion_date);
