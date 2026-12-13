-- BR-22: a delivery with no carrier pickup/transit event holds 구매확정 and settlement until staff
-- release it after the seller explains. Release is recorded on the seller order and audited.
ALTER TABLE seller_orders
    ADD COLUMN collection_hold_released_at TIMESTAMPTZ,
    ADD COLUMN collection_hold_released_by BIGINT REFERENCES users(id),
    ADD COLUMN collection_hold_note        TEXT CHECK (char_length(collection_hold_note) <= 500);

INSERT INTO permission (code, description) VALUES
    ('order:hold:release', 'Staff: release a delivered-without-pickup hold after the seller explains')
ON CONFLICT (code) DO NOTHING;
INSERT INTO role_permission (role, permission) VALUES
    ('ADMIN',     'order:hold:release'),
    ('DEVELOPER', 'order:hold:release')
ON CONFLICT (role, permission) DO NOTHING;
