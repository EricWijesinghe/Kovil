-- Activity points (review, OOTD, comment earns; M-19). Forward-only.
-- Reclaims reuse REVERSE_EARN, so only the earn kinds are added here.
ALTER TABLE points_journal DROP CONSTRAINT points_journal_kind_check;
ALTER TABLE points_journal ADD CONSTRAINT points_journal_kind_check CHECK (kind IN
    ('EARN_PURCHASE','EARN_CHECKIN','EARN_REFERRAL','SPEND_CHECKOUT','EXPIRE','REVERSE_EARN','RESTORE_SPEND',
     'EARN_PRICE_PROTECTION','EARN_REVIEW','EARN_OOTD','EARN_COMMENT'));
