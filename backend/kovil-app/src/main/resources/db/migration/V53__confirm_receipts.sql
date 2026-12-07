-- V53 buyer 구매확정 and receipt links (F07-01, F08-06).
-- Toss receipt URLs: card slip (receipt.url) and cash receipt (cashReceipt.receiptUrl).
SET lock_timeout = '3s';

ALTER TABLE payment
    ADD COLUMN receipt_url      TEXT,
    ADD COLUMN cash_receipt_url TEXT;

INSERT INTO permission (code, description) VALUES
    ('order:confirm',        'Buyer: confirm purchase (구매확정) of own delivered orders'),
    ('payment:receipt:read', 'Buyer: read card slip and cash receipt links of own orders')
ON CONFLICT (code) DO NOTHING;

INSERT INTO role_permission (role, permission) VALUES
    ('CUSTOMER', 'order:confirm'),
    ('CUSTOMER', 'payment:receipt:read')
ON CONFLICT (role, permission) DO NOTHING;
