-- Seller leave-the-platform request (S-35). At most one open request per seller.

CREATE TABLE seller_withdrawal (
    id           UUID        PRIMARY KEY,
    seller_id    BIGINT      NOT NULL REFERENCES users(id),
    status       TEXT        NOT NULL CHECK (status IN ('REQUESTED','COMPLETED')),
    requested_at TIMESTAMPTZ NOT NULL DEFAULT now()
);
CREATE UNIQUE INDEX seller_withdrawal_open ON seller_withdrawal (seller_id) WHERE status = 'REQUESTED';

INSERT INTO permission (code, description) VALUES
    ('seller:withdrawal:request', 'Seller: request to leave the platform')
ON CONFLICT (code) DO NOTHING;

INSERT INTO role_permission (role, permission) VALUES
    ('SELLER', 'seller:withdrawal:request')
ON CONFLICT DO NOTHING;
