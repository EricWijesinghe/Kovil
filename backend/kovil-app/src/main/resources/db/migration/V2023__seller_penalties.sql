-- Seller penalties (S-31, SC-05): warning ledger. Restriction is derived from it on read.

CREATE TABLE seller_penalty_warning (
    id         BIGSERIAL   PRIMARY KEY,
    seller_id  BIGINT      NOT NULL REFERENCES users(id),
    kind       TEXT        NOT NULL CHECK (kind IN ('RESPONSE_DELAY', 'SOLD_OUT_RATE')),
    source_ref TEXT        NOT NULL,
    issued_at  TIMESTAMPTZ NOT NULL,
    UNIQUE (seller_id, kind, source_ref)
);

CREATE INDEX seller_penalty_warning_seller_idx ON seller_penalty_warning (seller_id, issued_at);

INSERT INTO permission (code, description) VALUES
    ('seller:penalty:read', 'Seller: read own penalty warnings and exposure restriction')
ON CONFLICT (code) DO NOTHING;

INSERT INTO role_permission (role, permission) VALUES
    ('SELLER', 'seller:penalty:read')
ON CONFLICT DO NOTHING;
