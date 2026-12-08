-- Admin community (A-20, A-21): operator seed posts, pinning, and posting restrictions or suspensions.
ALTER TABLE community_post ADD COLUMN seed   BOOLEAN NOT NULL DEFAULT false;
ALTER TABLE community_post ADD COLUMN pinned BOOLEAN NOT NULL DEFAULT false;
CREATE INDEX community_post_pinned ON community_post (kind, id DESC) WHERE status = 'VISIBLE' AND pinned;

CREATE TABLE community_sanction (
    id          UUID        PRIMARY KEY,
    user_id     BIGINT      NOT NULL REFERENCES users(id),
    kind        TEXT        NOT NULL CHECK (kind IN ('POSTING_RESTRICTION', 'SUSPENSION')),
    reason      TEXT        NOT NULL CHECK (char_length(reason) BETWEEN 1 AND 500),
    actor_id    BIGINT      NOT NULL REFERENCES users(id),
    starts_at   TIMESTAMPTZ NOT NULL DEFAULT now(),
    expires_at  TIMESTAMPTZ,
    lifted_at   TIMESTAMPTZ
);
CREATE INDEX community_sanction_active ON community_sanction (user_id) WHERE lifted_at IS NULL;

INSERT INTO permission (code, description) VALUES
    ('community:admin:read',  'Read reported posts, seed posts and member sanctions'),
    ('community:admin:write', 'Hide, restore or delete posts; pin seed posts; restrict or suspend posting')
ON CONFLICT (code) DO NOTHING;

INSERT INTO role_permission (role, permission) VALUES
    ('STAFF',     'community:admin:read'),
    ('ADMIN',     'community:admin:read'),
    ('ADMIN',     'community:admin:write'),
    ('DEVELOPER', 'community:admin:read'),
    ('DEVELOPER', 'community:admin:write')
ON CONFLICT DO NOTHING;
