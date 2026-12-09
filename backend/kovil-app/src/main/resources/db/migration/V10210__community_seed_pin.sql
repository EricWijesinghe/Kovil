-- A-21: operator seed posts. seed marks a post written by an operations account (shown as PICK);
-- pinned posts lead the first feed page. Both default false, so existing posts are unchanged.
SET lock_timeout = '3s';

ALTER TABLE community_post
    ADD COLUMN seed   BOOLEAN NOT NULL DEFAULT FALSE,
    ADD COLUMN pinned BOOLEAN NOT NULL DEFAULT FALSE;

CREATE INDEX community_post_pinned ON community_post (kind, id DESC)
    WHERE status = 'VISIBLE' AND pinned;
