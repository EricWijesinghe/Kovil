-- S-31: response-delay warnings join the sold-out warnings in the seller penalty ledger (V5005).
-- Three cumulative warnings write an EXPOSURE_BLOCK row (14 days). Forward-only.
SET lock_timeout = '3s';

ALTER TABLE seller_penalty DROP CONSTRAINT IF EXISTS seller_penalty_kind_check;
ALTER TABLE seller_penalty ADD CONSTRAINT seller_penalty_kind_check
    CHECK (kind IN ('SOLD_OUT_WARNING', 'RESPONSE_DELAY_WARNING', 'EXPOSURE_BLOCK'));

INSERT INTO permission (code, description) VALUES
    ('seller:penalty:read', 'Seller: read own warnings and exposure limits')
ON CONFLICT (code) DO NOTHING;
INSERT INTO role_permission (role, permission) VALUES
    ('SELLER', 'seller:penalty:read')
ON CONFLICT (role, permission) DO NOTHING;
