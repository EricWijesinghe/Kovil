-- Seller store settings (S-05) and delisting requests (#245, #343). Money in whole KRW.

CREATE TABLE seller_store_settings (
    user_id               BIGINT      PRIMARY KEY REFERENCES seller_profiles(user_id),
    intro_ko              TEXT        NOT NULL DEFAULT '' CHECK (char_length(intro_ko) <= 2000),
    intro_en              TEXT        NOT NULL DEFAULT '' CHECK (char_length(intro_en) <= 2000),
    shipping_fee_krw      BIGINT      NOT NULL DEFAULT 0 CHECK (shipping_fee_krw BETWEEN 0 AND 100000),
    free_shipping_min_krw BIGINT      NULL CHECK (free_shipping_min_krw > 0),
    return_address        TEXT        NOT NULL DEFAULT '' CHECK (char_length(return_address) <= 300),
    return_fee_krw        BIGINT      NOT NULL DEFAULT 0 CHECK (return_fee_krw BETWEEN 0 AND 100000),
    alimtalk_phone        TEXT        NOT NULL DEFAULT '' CHECK (alimtalk_phone ~ '^(|01[0-9]{8,9})$'),
    updated_at            TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE TABLE seller_delisting_request (
    id           BIGSERIAL   PRIMARY KEY,
    seller_id    BIGINT      NOT NULL REFERENCES seller_profiles(user_id),
    status       TEXT        NOT NULL DEFAULT 'REQUESTED' CHECK (status IN ('REQUESTED','CANCELLED')),
    reason       TEXT        NOT NULL DEFAULT '' CHECK (char_length(reason) <= 500),
    requested_at TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE UNIQUE INDEX seller_delisting_one_open ON seller_delisting_request (seller_id)
    WHERE status = 'REQUESTED';

INSERT INTO permission (code, description) VALUES
    ('seller:store:read', 'Seller: read own store settings'),
    ('seller:store:manage', 'Seller: edit own store settings and request delisting')
ON CONFLICT (code) DO NOTHING;

INSERT INTO role_permission (role, permission) VALUES
    ('SELLER', 'seller:store:read'),
    ('SELLER', 'seller:store:manage')
ON CONFLICT DO NOTHING;
