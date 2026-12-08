-- Seller tools: onboarding documents (F09-01) and seller-owned ad campaigns (F13-04).

CREATE TABLE seller_application_document (
    user_id    BIGINT      NOT NULL REFERENCES users(id),
    doc_type   TEXT        NOT NULL CHECK (doc_type IN ('BUSINESS_REG','SALES_REG')),
    media_id   UUID        NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    PRIMARY KEY (user_id, doc_type)
);

INSERT INTO permission (code, description) VALUES
    ('ads:seller:manage', 'Seller: create, edit, pause and submit own ad campaigns and creatives'),
    ('ads:seller:read', 'Seller: read own ad campaigns, creatives and spend stats')
ON CONFLICT (code) DO NOTHING;

INSERT INTO role_permission (role, permission) VALUES
    ('SELLER', 'ads:seller:manage'),
    ('SELLER', 'ads:seller:read')
ON CONFLICT DO NOTHING;
