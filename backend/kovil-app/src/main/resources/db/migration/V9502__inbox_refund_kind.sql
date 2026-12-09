SET lock_timeout = '3s';

-- Refund-complete inbox items (C-59). Widens the kind check from V51.
ALTER TABLE notify_inbox DROP CONSTRAINT notify_inbox_kind_check;
ALTER TABLE notify_inbox ADD CONSTRAINT notify_inbox_kind_check
    CHECK (kind IN ('ORDER', 'QNA_ANSWER', 'DEAL', 'FOLLOWED_SHOP', 'REFUND'));
