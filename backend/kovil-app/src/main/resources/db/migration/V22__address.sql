-- V22: customer address book (PII sealed with shared FieldCipher) and address permissions.
-- Forward-only. Owner-only access is enforced in the app by filtering every query on user_id.
SET lock_timeout = '3s';

CREATE TABLE address (
    id             BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    public_id      UUID DEFAULT gen_random_uuid()        NOT NULL UNIQUE,                 -- UUIDv7 set by the app
    user_id        BIGINT      NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    country_code   TEXT        NOT NULL DEFAULT 'KR' CHECK (country_code ~ '^[A-Z]{2}$'),
    recipient_enc  BYTEA       NOT NULL,                        -- FieldCipher envelope
    phone_enc      BYTEA       NOT NULL,
    road_ko_enc    BYTEA,                                       -- required when KR
    road_en_enc    BYTEA,                                       -- required when non-KR
    detail_enc     BYTEA       NOT NULL,
    postal_code    TEXT        NOT NULL CHECK (char_length(postal_code) BETWEEN 1 AND 12),
    is_default     BOOLEAN     NOT NULL DEFAULT FALSE,
    created_at     TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at     TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT address_kr_road_ko CHECK (country_code <> 'KR' OR road_ko_enc IS NOT NULL),
    CONSTRAINT address_foreign_road_en CHECK (country_code = 'KR' OR road_en_enc IS NOT NULL)
);

CREATE INDEX address_user_idx ON address (user_id, id);
-- At most one default address per user.
CREATE UNIQUE INDEX address_one_default_uq ON address (user_id) WHERE is_default;

INSERT INTO permission (code, description) VALUES
    ('address:search', 'Search road addresses through juso (rate limited per user)'),
    ('address:manage', 'Create, read, update and delete the caller''s own addresses')
ON CONFLICT (code) DO NOTHING;

INSERT INTO role_permission (role, permission) VALUES
    ('CUSTOMER', 'address:search'),
    ('CUSTOMER', 'address:manage'),
    ('SELLER',   'address:search'),
    ('SELLER',   'address:manage')
ON CONFLICT (role, permission) DO NOTHING;
