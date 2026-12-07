-- F05-04 / F15-02: coupons and promos. Money in whole KRW. Stacking (one PLATFORM + one SELLER per
-- order) is enforced in PromoService; the DB enforces per-coupon shape and quota bounds.

INSERT INTO permission (code, description) VALUES
    ('promo:manage', 'Create, pause and issue coupons'),
    ('promo:read',   'Read coupon definitions and redemptions'),
    ('promo:use',    'Own coupon wallet, claim codes, preview and apply at checkout')
ON CONFLICT (code) DO NOTHING;

INSERT INTO role_permission (role, permission) VALUES
    ('DEVELOPER', 'promo:manage'), ('DEVELOPER', 'promo:read'),
    ('ADMIN',     'promo:manage'), ('ADMIN',     'promo:read'),
    ('STAFF',     'promo:read'),
    ('CUSTOMER',  'promo:use')
ON CONFLICT (role, permission) DO NOTHING;

CREATE TABLE promo_coupon (
    id              UUID        PRIMARY KEY,
    code_hash       TEXT        NOT NULL UNIQUE CHECK (length(code_hash) = 64),
    name            TEXT        NOT NULL CHECK (length(name) BETWEEN 1 AND 120),
    funding         TEXT        NOT NULL CHECK (funding IN ('PLATFORM','SELLER')),
    seller_user_id  BIGINT      REFERENCES users(id),
    kind            TEXT        NOT NULL CHECK (kind IN ('FIXED','PERCENT')),
    value_krw       BIGINT      CHECK (value_krw IS NULL OR value_krw > 0),
    percent         INT         CHECK (percent IS NULL OR percent BETWEEN 1 AND 100),
    cap_krw         BIGINT      CHECK (cap_krw IS NULL OR cap_krw > 0),
    min_spend_krw   BIGINT      NOT NULL DEFAULT 0 CHECK (min_spend_krw >= 0),
    starts_at       TIMESTAMPTZ NOT NULL,
    ends_at         TIMESTAMPTZ NOT NULL,
    per_user_limit  INT         NOT NULL DEFAULT 1 CHECK (per_user_limit > 0),
    total_quota     INT         CHECK (total_quota IS NULL OR total_quota > 0),
    redeemed_count  INT         NOT NULL DEFAULT 0 CHECK (redeemed_count >= 0),
    status          TEXT        NOT NULL DEFAULT 'ACTIVE' CHECK (status IN ('ACTIVE','PAUSED')),
    created_at      TIMESTAMPTZ NOT NULL DEFAULT now(),
    CHECK (ends_at > starts_at),
    CHECK ((kind = 'FIXED' AND value_krw IS NOT NULL AND percent IS NULL)
        OR (kind = 'PERCENT' AND percent IS NOT NULL AND value_krw IS NULL)),
    CHECK ((funding = 'SELLER') = (seller_user_id IS NOT NULL)),
    CHECK (total_quota IS NULL OR redeemed_count <= total_quota)
);

CREATE TABLE promo_wallet (
    id          UUID        PRIMARY KEY,
    coupon_id   UUID        NOT NULL REFERENCES promo_coupon(id),
    user_id     BIGINT      NOT NULL REFERENCES users(id),
    issued_at   TIMESTAMPTZ NOT NULL DEFAULT now(),
    UNIQUE (coupon_id, user_id)
);

-- order_id has no FK: the reservation is written inside the checkout transaction, before the order row
-- is inserted in that same transaction. Keyed by (order_id, coupon_id) so a retry cannot double-reserve.
CREATE TABLE promo_redemption (
    id           UUID        PRIMARY KEY,
    coupon_id    UUID        NOT NULL REFERENCES promo_coupon(id),
    user_id      BIGINT      NOT NULL REFERENCES users(id),
    order_id     UUID        NOT NULL,
    discount_krw BIGINT      NOT NULL CHECK (discount_krw > 0),
    state        TEXT        NOT NULL CHECK (state IN ('RESERVED','COMMITTED','RELEASED')),
    created_at   TIMESTAMPTZ NOT NULL DEFAULT now(),
    UNIQUE (order_id, coupon_id)
);

CREATE INDEX promo_redemption_user_coupon_idx ON promo_redemption (coupon_id, user_id)
    WHERE state <> 'RELEASED';
CREATE INDEX promo_redemption_order_idx ON promo_redemption (order_id);
