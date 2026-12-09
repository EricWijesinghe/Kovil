-- Staff community moderation (A-13): user sanctions on community posting. A POSTING_RESTRICTED row
-- ends by itself after 7 days; a SUSPENDED row lasts until lifted (ends_at NULL).
CREATE TABLE community_restriction (
    id          UUID        PRIMARY KEY,
    user_id     BIGINT      NOT NULL REFERENCES users(id),
    kind        TEXT        NOT NULL CHECK (kind IN ('POSTING_RESTRICTED', 'SUSPENDED')),
    reason      TEXT        NOT NULL CHECK (char_length(reason) BETWEEN 1 AND 500),
    actor_id    BIGINT      NOT NULL REFERENCES users(id),
    starts_at   TIMESTAMPTZ NOT NULL DEFAULT now(),
    ends_at     TIMESTAMPTZ,
    lifted_at   TIMESTAMPTZ
);
CREATE INDEX community_restriction_active ON community_restriction (user_id) WHERE lifted_at IS NULL;

INSERT INTO permission (code, description) VALUES
    ('community:moderate', 'Staff: list reported community posts, hide, restore or delete them'),
    ('community:sanction', 'Admin: restrict or suspend a member''s community posting')
ON CONFLICT (code) DO NOTHING;
INSERT INTO role_permission (role, permission) VALUES
    ('STAFF',     'community:moderate'),
    ('ADMIN',     'community:moderate'),
    ('ADMIN',     'community:sanction'),
    ('DEVELOPER', 'community:moderate'),
    ('DEVELOPER', 'community:sanction')
ON CONFLICT (role, permission) DO NOTHING;
