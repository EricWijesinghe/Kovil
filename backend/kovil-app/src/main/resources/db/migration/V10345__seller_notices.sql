-- S-31 / S-34: commission change notices (30 days ahead) and the permissions to read warnings and notices.
-- The warning ledger is seller_penalty (V5005). Forward-only.
SET lock_timeout = '3s';

CREATE TABLE seller_notice (
    id            UUID          PRIMARY KEY,
    kind          TEXT          NOT NULL CHECK (kind IN ('COMMISSION_CHANGE')),
    rate_percent  NUMERIC(5,2)  NOT NULL CHECK (rate_percent >= 0 AND rate_percent <= 100),
    effective_at  TIMESTAMPTZ   NOT NULL,
    created_at    TIMESTAMPTZ   NOT NULL DEFAULT now()
);
CREATE INDEX seller_notice_created ON seller_notice (created_at DESC);

INSERT INTO permission (code, description) VALUES
    ('seller:notice:read',  'Seller: read notices and own warning history'),
    ('seller:notice:write', 'Admin: publish seller notices such as commission changes')
ON CONFLICT (code) DO NOTHING;
INSERT INTO role_permission (role, permission) VALUES
    ('SELLER',    'seller:notice:read'),
    ('ADMIN',     'seller:notice:write'),
    ('DEVELOPER', 'seller:notice:write')
ON CONFLICT (role, permission) DO NOTHING;
