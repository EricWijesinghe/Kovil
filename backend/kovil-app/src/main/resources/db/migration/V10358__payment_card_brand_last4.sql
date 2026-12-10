-- Card brand and last 4 digits from the PG approval response. Never the full or masked number.
-- Old rows stay NULL; the console shows a dash for them (no backfill is possible).
ALTER TABLE payment
    ADD COLUMN card_brand VARCHAR(32),
    ADD COLUMN card_last4 CHAR(4) CHECK (card_last4 ~ '^[0-9]{4}$');
