-- V47: server-side recently viewed products (FR-CUS-016). Capped at 100 rows per user by the service.
SET lock_timeout = '3s';

CREATE TABLE recently_viewed (
    user_id    BIGINT      NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    product_id BIGINT      NOT NULL REFERENCES products(id) ON DELETE CASCADE,
    viewed_at  TIMESTAMPTZ NOT NULL DEFAULT now(),
    PRIMARY KEY (user_id, product_id)
);

CREATE INDEX recently_viewed_user_recent_idx ON recently_viewed (user_id, viewed_at DESC);

INSERT INTO permission (code, description) VALUES
    ('recent:read',  'Read own recently viewed products'),
    ('recent:write', 'Record, merge and clear own recently viewed products')
ON CONFLICT (code) DO NOTHING;

INSERT INTO role_permission (role, permission) VALUES
    ('CUSTOMER', 'recent:read'),
    ('CUSTOMER', 'recent:write')
ON CONFLICT (role, permission) DO NOTHING;
