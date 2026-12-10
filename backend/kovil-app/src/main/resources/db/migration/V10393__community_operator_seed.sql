-- Operator (Kovil account) seed posts (A-21). Pinned operator posts are listed on the admin seed screen.
SET lock_timeout = '3s';

ALTER TABLE community_post
    ADD COLUMN operator_post BOOLEAN     NOT NULL DEFAULT false,
    ADD COLUMN pinned_at     TIMESTAMPTZ;

CREATE INDEX community_post_operator_pinned ON community_post (pinned_at DESC, id DESC)
    WHERE operator_post AND pinned_at IS NOT NULL AND status = 'VISIBLE';
