-- FINANCE may propose and approve payouts and refunds. Maker-checker is unchanged: the server
-- rejects approval by the proposer (payout_four_eyes CHECK and PayoutService).
INSERT INTO role_permission (role, permission) VALUES
    ('FINANCE', 'payout:propose'),
    ('FINANCE', 'payout:approve'),
    ('FINANCE', 'finance:payment:read'),
    ('FINANCE', 'finance:payment:refund'),
    ('FINANCE', 'finance:refund:read'),
    ('FINANCE', 'finance:settlement:read')
ON CONFLICT DO NOTHING;
