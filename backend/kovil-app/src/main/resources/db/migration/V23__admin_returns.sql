-- Staff oversight of return requests (list, filter, detail). Read-only.
INSERT INTO permission (code, description) VALUES
    ('admin:return:read', 'Staff: list and read all return requests')
ON CONFLICT (code) DO NOTHING;
INSERT INTO role_permission (role, permission) VALUES
    ('ADMIN', 'admin:return:read')
ON CONFLICT (role, permission) DO NOTHING;
