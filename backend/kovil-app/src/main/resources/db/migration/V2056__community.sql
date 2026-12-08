-- V93: community module (C-60..C-62). OOTD posts, questions, comments, likes, saves, reports, blocks.
-- Counters are bumped in the same transaction as the link row. Posts reach HIDDEN at 3 reports (#224).
SET lock_timeout = '3s';

CREATE TABLE community_post (
    id             BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    public_id      UUID        NOT NULL UNIQUE DEFAULT gen_random_uuid(),
    author_id      BIGINT      NOT NULL REFERENCES users(id),
    kind           TEXT        NOT NULL CHECK (kind IN ('OOTD', 'QUESTION')),
    body           TEXT        NOT NULL CHECK (char_length(body) BETWEEN 1 AND 2000),
    photo_key      TEXT,
    status         TEXT        NOT NULL DEFAULT 'VISIBLE' CHECK (status IN ('VISIBLE', 'HIDDEN', 'DELETED')),
    like_count     BIGINT      NOT NULL DEFAULT 0 CHECK (like_count >= 0),
    comment_count  BIGINT      NOT NULL DEFAULT 0 CHECK (comment_count >= 0),
    report_count   INT         NOT NULL DEFAULT 0 CHECK (report_count >= 0),
    created_at     TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at     TIMESTAMPTZ NOT NULL DEFAULT now()
);
CREATE INDEX community_post_feed ON community_post (kind, id DESC) WHERE status = 'VISIBLE';

CREATE TABLE community_post_product (
    post_id     BIGINT NOT NULL REFERENCES community_post(id) ON DELETE CASCADE,
    product_id  BIGINT NOT NULL REFERENCES products(id),
    PRIMARY KEY (post_id, product_id)
);

CREATE TABLE community_comment (
    id          BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    public_id   UUID        NOT NULL UNIQUE DEFAULT gen_random_uuid(),
    post_id     BIGINT      NOT NULL REFERENCES community_post(id) ON DELETE CASCADE,
    author_id   BIGINT      NOT NULL REFERENCES users(id),
    body        TEXT        NOT NULL CHECK (char_length(body) BETWEEN 1 AND 1000),
    status      TEXT        NOT NULL DEFAULT 'VISIBLE' CHECK (status IN ('VISIBLE', 'HIDDEN', 'DELETED')),
    created_at  TIMESTAMPTZ NOT NULL DEFAULT now()
);
CREATE INDEX community_comment_post ON community_comment (post_id, id);

CREATE TABLE community_like (
    user_id     BIGINT      NOT NULL REFERENCES users(id),
    post_id     BIGINT      NOT NULL REFERENCES community_post(id) ON DELETE CASCADE,
    created_at  TIMESTAMPTZ NOT NULL DEFAULT now(),
    PRIMARY KEY (user_id, post_id)
);

CREATE TABLE community_save (
    user_id     BIGINT      NOT NULL REFERENCES users(id),
    post_id     BIGINT      NOT NULL REFERENCES community_post(id) ON DELETE CASCADE,
    created_at  TIMESTAMPTZ NOT NULL DEFAULT now(),
    PRIMARY KEY (user_id, post_id)
);

CREATE TABLE community_report (
    id           BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    reporter_id  BIGINT      NOT NULL REFERENCES users(id),
    post_id      BIGINT      NOT NULL REFERENCES community_post(id) ON DELETE CASCADE,
    reason       TEXT        NOT NULL CHECK (char_length(reason) BETWEEN 1 AND 500),
    created_at   TIMESTAMPTZ NOT NULL DEFAULT now(),
    UNIQUE (reporter_id, post_id)
);

CREATE TABLE community_block (
    blocker_id  BIGINT      NOT NULL REFERENCES users(id),
    blocked_id  BIGINT      NOT NULL REFERENCES users(id),
    created_at  TIMESTAMPTZ NOT NULL DEFAULT now(),
    PRIMARY KEY (blocker_id, blocked_id),
    CHECK (blocker_id <> blocked_id)
);

INSERT INTO permission (code, description) VALUES
    ('community:write', 'Post OOTD and questions, comment, like, save, report and block (community)')
ON CONFLICT (code) DO NOTHING;

INSERT INTO role_permission (role, permission) VALUES
    ('CUSTOMER', 'community:write')
ON CONFLICT DO NOTHING;
