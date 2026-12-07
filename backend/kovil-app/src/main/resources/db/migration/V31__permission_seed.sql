-- V31: seed every permission string used by @PreAuthorize (ADR-018). Idempotent, forward-only.
-- Customer and seller grants are least-privileged; STAFF and ADMIN get ops grants; DEVELOPER holds all.
SET lock_timeout = '3s';

INSERT INTO permission (code, description) VALUES
    ('seller:product:write', 'Create and update own seller products'),
    ('seller:profile:read',  'Read own seller profile'),
    ('seller:kyc:read',      'Read seller KYC documents'),
    ('seller:kyc:review',    'Approve or reject seller applications'),
    ('product:review',       'Review and approve product listings')
ON CONFLICT (code) DO NOTHING;

INSERT INTO role_permission (role, permission) VALUES
    ('SELLER',  'seller:product:write'),
    ('SELLER',  'seller:profile:read'),
    ('STAFF',   'product:review'),
    ('STAFF',   'seller:kyc:read'),
    ('ADMIN',   'product:review'),
    ('ADMIN',   'seller:kyc:read'),
    ('ADMIN',   'seller:kyc:review')
ON CONFLICT (role, permission) DO NOTHING;

-- DEVELOPER sits at the top of the hierarchy: every permission, including setting:critical:write.
-- ADMIN is deliberately not granted setting:critical:write (ADR-018, ADR-019).
INSERT INTO role_permission (role, permission)
SELECT 'DEVELOPER', code FROM permission
ON CONFLICT (role, permission) DO NOTHING;
