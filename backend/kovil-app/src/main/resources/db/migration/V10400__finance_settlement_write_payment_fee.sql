-- 재무 (FINANCE) processes refunds and payouts (test guide TG-B5) and owns 결제수수료 (SP 2.8).
-- finance:settlement:write saves the weekly statement and, with payout:propose, proposes its payout
-- batch. Maker-checker is unchanged: PayoutService and the payout_four_eyes CHECK still reject
-- approval by the proposer. settlement:paymentfee:manage changes payment fee rates only; category
-- commission and the PG contract rate stay on settlement:fee:manage (ADMIN).
INSERT INTO permission (code, description) VALUES
    ('settlement:paymentfee:manage', 'Change payment fee rates (FINANCE and ADMIN; increases need 30-day notice)')
ON CONFLICT (code) DO NOTHING;

INSERT INTO role_permission (role, permission) VALUES
    ('FINANCE', 'finance:settlement:write'),
    ('FINANCE', 'settlement:paymentfee:manage'),
    ('ADMIN', 'settlement:paymentfee:manage'),
    ('DEVELOPER', 'settlement:paymentfee:manage')
ON CONFLICT DO NOTHING;
