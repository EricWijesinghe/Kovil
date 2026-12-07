-- A payout whose provider call ended ambiguously (timeout, lost response) is flagged here. Redispatch
-- skips flagged rows; the status poll decides them.
ALTER TABLE payout ADD COLUMN dispatch_unknown BOOLEAN NOT NULL DEFAULT FALSE;
