-- Chat reply deadline (C-34). Buyer message starts a 24-business-hour seller reply clock;
-- a seller reply stops it; a breach sets delayed_at and puts the thread in the admin escalation queue.
ALTER TABLE chat_thread ADD COLUMN reply_due_at TIMESTAMPTZ;
ALTER TABLE chat_thread ADD COLUMN delayed_at   TIMESTAMPTZ;

CREATE INDEX chat_thread_reply_due_idx ON chat_thread (reply_due_at) WHERE reply_due_at IS NOT NULL;
CREATE INDEX chat_thread_delayed_idx   ON chat_thread (delayed_at)   WHERE delayed_at IS NOT NULL;

INSERT INTO permission (code, description) VALUES
    ('chat:escalation:read', 'Admin: list chat threads escalated for a missed seller reply')
ON CONFLICT (code) DO NOTHING;
INSERT INTO role_permission (role, permission) VALUES
    ('ADMIN',     'chat:escalation:read'),
    ('DEVELOPER', 'chat:escalation:read')
ON CONFLICT (role, permission) DO NOTHING;
