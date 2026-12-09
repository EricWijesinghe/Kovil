-- A-20: staff review of reported community posts (hide, delete). Granted to ADMIN and STAFF.
SET lock_timeout = '3s';

INSERT INTO permission (code, description) VALUES
    ('community:moderate', 'Staff: list reported community posts and hide or delete them')
ON CONFLICT (code) DO NOTHING;

INSERT INTO role_permission (role, permission) VALUES
    ('ADMIN', 'community:moderate'),
    ('STAFF', 'community:moderate')
ON CONFLICT DO NOTHING;
