-- Seller fee-change notices (S-34). Publish time is stored per version; rows are immutable once
-- effective, so this only adds a column. Pre-existing versions take the migration time.
-- shortcut: backfilled published_at is migration time, not the real notice date, upgrade by
-- importing the admin audit timestamps.
ALTER TABLE fee_policy ADD COLUMN published_at TIMESTAMPTZ NOT NULL DEFAULT now();
ALTER TABLE payment_method_fee_policy ADD COLUMN published_at TIMESTAMPTZ NOT NULL DEFAULT now();
