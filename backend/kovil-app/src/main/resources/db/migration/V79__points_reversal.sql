-- Points reversal for cancels and returns. A clawback the balance cannot cover is recorded as owed:
-- spend stays blocked and every later credit repays owed before it becomes spendable. The cash
-- refund is never reduced by loyalty (ADR-MRP-1).
ALTER TABLE points_account ADD COLUMN owed BIGINT NOT NULL DEFAULT 0 CHECK (owed >= 0);
ALTER TABLE points_journal DROP CONSTRAINT points_journal_kind_check;
ALTER TABLE points_journal ADD CONSTRAINT points_journal_kind_check CHECK (kind IN
    ('EARN_PURCHASE','EARN_CHECKIN','EARN_REFERRAL','SPEND_CHECKOUT','EXPIRE','REVERSE_EARN','RESTORE_SPEND'));
