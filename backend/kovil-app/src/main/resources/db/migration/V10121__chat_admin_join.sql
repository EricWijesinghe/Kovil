-- S-30: a Kovil admin joins a buyer-seller thread. One admin per thread; the join is one-way.
-- Depends on V1050 (chat_thread) and V4000 (chat permissions seed pattern).
SET lock_timeout = '3s';

ALTER TABLE chat_thread
    ADD COLUMN admin_user_id   BIGINT REFERENCES users(id),
    ADD COLUMN admin_joined_at TIMESTAMPTZ,
    ADD CONSTRAINT chat_thread_admin_joined_pair
        CHECK ((admin_user_id IS NULL) = (admin_joined_at IS NULL));

INSERT INTO permission (code, description) VALUES
    ('chat:admin:write', 'Admin: join a buyer-seller chat thread and reply as Kovil admin')
ON CONFLICT (code) DO NOTHING;
INSERT INTO role_permission (role, permission) VALUES
    ('ADMIN',     'chat:admin:write'),
    ('DEVELOPER', 'chat:admin:write')
ON CONFLICT (role, permission) DO NOTHING;
