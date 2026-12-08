-- Settlement statements: store the take rates on each line at order time (S-33 rate snapshot).
-- fee_policy rows are immutable once effective, so the backfill copies the same values.

ALTER TABLE seller_settlement
    ADD COLUMN commission_rate_bp INT,
    ADD COLUMN pg_fee_rate_bp     INT;

UPDATE seller_settlement s
   SET commission_rate_bp = p.rate_bp,
       pg_fee_rate_bp     = p.pg_pass_through_bp
  FROM fee_policy p
 WHERE p.id = s.fee_policy_id;

ALTER TABLE seller_settlement
    ALTER COLUMN commission_rate_bp SET NOT NULL,
    ALTER COLUMN pg_fee_rate_bp SET NOT NULL,
    ADD CONSTRAINT seller_settlement_rate_bp_chk
        CHECK (commission_rate_bp BETWEEN 0 AND 3000 AND pg_fee_rate_bp BETWEEN 0 AND 1000);
