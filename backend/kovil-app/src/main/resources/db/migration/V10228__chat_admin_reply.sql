-- C-34: Kovil admin joins an escalated chat thread and replies. Admin rows are marked so the
-- thread shows the black admin bubble to both parties. Admin replies never start a reply clock.
ALTER TABLE chat_message ADD COLUMN from_admin BOOLEAN NOT NULL DEFAULT FALSE;

INSERT INTO permission (code, description) VALUES
    ('chat:admin:write', 'Admin: reply in an escalated chat thread')
ON CONFLICT (code) DO NOTHING;
INSERT INTO role_permission (role, permission) VALUES
    ('ADMIN',     'chat:admin:write'),
    ('DEVELOPER', 'chat:admin:write')
ON CONFLICT (role, permission) DO NOTHING;
