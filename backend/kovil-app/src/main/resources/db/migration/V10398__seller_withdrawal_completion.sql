-- Completion of a seller leave request by admin (S-35). Completed requests keep the seller's products hidden.

ALTER TABLE seller_withdrawal ADD COLUMN completed_at TIMESTAMPTZ;

INSERT INTO permission (code, description) VALUES
    ('seller:withdrawal:process', 'Admin: complete a seller leave request and delist')
ON CONFLICT (code) DO NOTHING;

INSERT INTO role_permission (role, permission) VALUES
    ('ADMIN', 'seller:withdrawal:process')
ON CONFLICT DO NOTHING;
