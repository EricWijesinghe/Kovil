SET lock_timeout = '3s';

-- Per-kind inbox toggles (issue 251). Absence of a row means enabled, so existing users keep every kind.
ALTER TABLE notify_inbox DROP CONSTRAINT notify_inbox_kind_check;
ALTER TABLE notify_inbox ADD CONSTRAINT notify_inbox_kind_check CHECK (kind IN (
    'ORDER', 'QNA_ANSWER', 'DEAL', 'FOLLOWED_SHOP',
    'CHAT', 'COMMUNITY_COMMENT', 'POINTS_EARNED', 'POINTS_EXPIRING', 'REFUND'));

CREATE TABLE notify_kind_preference (
    user_id     BIGINT      NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    kind        TEXT        NOT NULL CHECK (kind IN (
        'ORDER', 'QNA_ANSWER', 'DEAL', 'FOLLOWED_SHOP',
        'CHAT', 'COMMUNITY_COMMENT', 'POINTS_EARNED', 'POINTS_EXPIRING', 'REFUND')),
    enabled     BOOLEAN     NOT NULL,
    updated_at  TIMESTAMPTZ NOT NULL DEFAULT now(),
    PRIMARY KEY (user_id, kind)
);
