-- A-21: operator seed posts (Kovil account) with pin. Existing rows are user posts, unpinned.
SET lock_timeout = '3s';

ALTER TABLE community_post
    ADD COLUMN is_pinned   BOOLEAN NOT NULL DEFAULT FALSE,
    ADD COLUMN author_kind TEXT    NOT NULL DEFAULT 'USER' CHECK (author_kind IN ('USER', 'KOVIL'));

CREATE INDEX community_post_pinned ON community_post (kind, id DESC)
    WHERE status = 'VISIBLE' AND is_pinned;
