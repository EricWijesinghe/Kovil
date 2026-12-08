-- V93: finance refund lookup, certificate resend and weekly settlement statement (ADM-09, #217, #364).
-- Forward-only. Permissions are granted to ADMIN until the FINANCE sub-role lands (admin-rbac-finance-2fa).
SET lock_timeout = '3s';

-- shortcut: cancel_approval_no is filled when the PG cancel response is parsed; null until then.
ALTER TABLE payment_refund ADD COLUMN cancel_approval_no TEXT;

INSERT INTO permission (code, description) VALUES
    ('finance:refund:read',     'Finance: look up refunds and resend cancellation certificates'),
    ('finance:settlement:read', 'Finance: read the weekly settlement statement from the ledger')
ON CONFLICT (code) DO NOTHING;

INSERT INTO role_permission (role, permission) VALUES
    ('ADMIN', 'finance:refund:read'),
    ('ADMIN', 'finance:settlement:read')
ON CONFLICT DO NOTHING;
