-- V46: buyer wishlist (product likes), shop follows, denormalized counters (FR-CUS-016).
-- Counters are bumped in the same transaction as the link row. Deltas are applied with GREATEST(.., 0),
-- so a CHECK violation can never fail a like or unlike.
SET lock_timeout = '3s';

CREATE TABLE product_like (
    id          BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    user_id     BIGINT      NOT NULL REFERENCES users(id),
    product_id  BIGINT      NOT NULL REFERENCES products(id) ON DELETE CASCADE,
    created_at  TIMESTAMPTZ NOT NULL DEFAULT now(),
    UNIQUE (user_id, product_id)
);
CREATE INDEX product_like_product ON product_like (product_id);

CREATE TABLE shop_follow (
    id           BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    follower_id  BIGINT      NOT NULL REFERENCES users(id),
    seller_id    BIGINT      NOT NULL REFERENCES seller_profiles(user_id),
    created_at   TIMESTAMPTZ NOT NULL DEFAULT now(),
    UNIQUE (follower_id, seller_id),
    CHECK (follower_id <> seller_id)
);
CREATE INDEX shop_follow_seller ON shop_follow (seller_id);

ALTER TABLE products ADD COLUMN like_count BIGINT NOT NULL DEFAULT 0 CHECK (like_count >= 0);
ALTER TABLE seller_profiles ADD COLUMN follower_count BIGINT NOT NULL DEFAULT 0 CHECK (follower_count >= 0);

INSERT INTO permission (code, description) VALUES
    ('social:write', 'Like products and follow shops (buyer wishlist)');

INSERT INTO role_permission (role, permission) VALUES
    ('CUSTOMER', 'social:write');
