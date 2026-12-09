-- A-20: community moderation. Staff hide, delete, keep or restore posts; members get a posting limit
-- (7 days) or a suspension (permanent until lifted). One active row per member; a new one replaces it.
SET lock_timeout = '3s';

CREATE TABLE community_sanction (
    id          BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    user_id     BIGINT      NOT NULL REFERENCES users(id),
    kind        TEXT        NOT NULL CHECK (kind IN ('POSTING_LIMIT', 'SUSPENSION')),
    reason      TEXT        NOT NULL CHECK (char_length(reason) BETWEEN 1 AND 500),
    expires_at  TIMESTAMPTZ,
    created_by  BIGINT      NOT NULL REFERENCES users(id),
    created_at  TIMESTAMPTZ NOT NULL DEFAULT now(),
    lifted_at   TIMESTAMPTZ,
    CHECK (lifted_at IS NULL OR lifted_at >= created_at)
);
CREATE UNIQUE INDEX community_sanction_active ON community_sanction (user_id) WHERE lifted_at IS NULL;

INSERT INTO permission (code, description) VALUES
    ('community:moderate', 'Hide, delete, keep or restore community posts; limit or suspend posting (community)');

INSERT INTO role_permission (role, permission) VALUES
    ('ADMIN', 'community:moderate'),
    ('STAFF', 'community:moderate');
