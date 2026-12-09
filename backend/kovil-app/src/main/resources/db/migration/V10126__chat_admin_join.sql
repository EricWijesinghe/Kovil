-- S-30: a Kovil admin joins a thread. Admin posts are flagged so both apps show the admin label.
SET lock_timeout = '3s';

ALTER TABLE chat_message ADD COLUMN from_admin BOOLEAN NOT NULL DEFAULT false;

INSERT INTO permission (code, description) VALUES
    ('chat:admin:write', 'Admin: post into a chat thread as Kovil staff')
ON CONFLICT (code) DO NOTHING;
INSERT INTO role_permission (role, permission) VALUES
    ('ADMIN',     'chat:admin:write'),
    ('DEVELOPER', 'chat:admin:write')
ON CONFLICT (role, permission) DO NOTHING;
