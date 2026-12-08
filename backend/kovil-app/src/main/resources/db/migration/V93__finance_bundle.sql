-- V93: FINANCE permission bundle (ADR-056, M-47). Widen every role CHECK to include FINANCE.
SET lock_timeout = '3s';

ALTER TABLE users DROP CONSTRAINT users_role_check;
ALTER TABLE users ADD CONSTRAINT users_role_check
    CHECK (role IN ('DEVELOPER','ADMIN','FINANCE','STAFF','SELLER','CUSTOMER'));

ALTER TABLE user_role DROP CONSTRAINT user_role_role_check;
ALTER TABLE user_role ADD CONSTRAINT user_role_role_check
    CHECK (role IN ('DEVELOPER','ADMIN','FINANCE','STAFF','SELLER','CUSTOMER'));

ALTER TABLE role_permission DROP CONSTRAINT role_permission_role_check;
ALTER TABLE role_permission ADD CONSTRAINT role_permission_role_check
    CHECK (role IN ('DEVELOPER','ADMIN','FINANCE','STAFF','SELLER','CUSTOMER'));

ALTER TABLE audit_log DROP CONSTRAINT audit_log_actor_role_check;
ALTER TABLE audit_log ADD CONSTRAINT audit_log_actor_role_check
    CHECK (actor_role IN ('DEVELOPER','ADMIN','FINANCE','STAFF','SELLER','CUSTOMER'));

INSERT INTO permission (code, description) VALUES
    ('finance:access', 'Open finance screens (PC only, TOTP step-up)')
ON CONFLICT (code) DO NOTHING;

INSERT INTO role_permission (role, permission) VALUES
    ('FINANCE',   'finance:access'),
    ('DEVELOPER', 'finance:access')
ON CONFLICT (role, permission) DO NOTHING;
