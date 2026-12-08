-- Seller staff memberships (S-04). One membership per staff user; the seller is the approved-seller
-- profile owner (seller_profiles.user_id). Permissions are resolved by rbac, never stored as roles.
CREATE TABLE seller_staff (
    id             BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    public_id      UUID        NOT NULL DEFAULT gen_random_uuid() UNIQUE,
    seller_user_id BIGINT      NOT NULL REFERENCES users(id),
    staff_user_id  BIGINT      NOT NULL UNIQUE REFERENCES users(id),
    staff_role     TEXT        NOT NULL CHECK (staff_role IN ('REPRESENTATIVE', 'PRODUCTS', 'ORDERS_CS')),
    granted_by     BIGINT      REFERENCES users(id),
    created_at     TIMESTAMPTZ NOT NULL DEFAULT now(),
    CHECK (seller_user_id <> staff_user_id)
);
CREATE INDEX seller_staff_seller_idx ON seller_staff (seller_user_id);

INSERT INTO permission (code, description) VALUES
    ('seller:products:write',  'Create and edit the seller products'),
    ('seller:orders:write',    'Confirm and ship the seller orders'),
    ('seller:cs:write',        'Answer customer chats and claims for the seller'),
    ('seller:settlement:read', 'View the seller settlement account and sales revenue'),
    ('seller:staff:manage',    'Invite, re-role and remove seller staff')
ON CONFLICT (code) DO NOTHING;
