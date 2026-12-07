-- V66: security hardening (wave 11, sec-harden). Forward-only.
-- Plaintext review body metrics are sealed by ReviewMetricBackfill at boot; the plaintext columns
-- are nulled there and dropped in a later migration once every environment has run it.

-- AI budget: one counter per Seoul month, reserved by conditional UPDATE (issue #171).
CREATE TABLE ai_budget_month (
  month_start DATE   PRIMARY KEY,
  tokens_used BIGINT NOT NULL DEFAULT 0 CHECK (tokens_used >= 0)
);

-- Step-up single use: a grant hash is recorded once it is consumed. Rows purge after expiry.
CREATE TABLE step_up_consumed (
  token_hash BYTEA       PRIMARY KEY,
  user_id    BIGINT      NOT NULL,
  expires_at TIMESTAMPTZ NOT NULL
);
CREATE INDEX step_up_consumed_expiry ON step_up_consumed (expires_at);

-- Body metrics: encrypted envelopes plus 5 cm / 5 kg bands for similar-buyer stats (issue #172).
ALTER TABLE review
  ADD COLUMN height_enc  BYTEA,
  ADD COLUMN weight_enc  BYTEA,
  ADD COLUMN height_band SMALLINT,
  ADD COLUMN weight_band SMALLINT;

UPDATE review
   SET height_band = height_cm / 5,
       weight_band = weight_kg / 5
 WHERE height_cm IS NOT NULL OR weight_kg IS NOT NULL;

ALTER TABLE review
  ADD CONSTRAINT review_body_enc_opt_in CHECK (
    body_opt_in OR (height_enc IS NULL AND weight_enc IS NULL
                    AND height_band IS NULL AND weight_band IS NULL));

CREATE INDEX review_fit_band ON review (product_id, height_band, weight_band)
  WHERE status = 'PUBLISHED' AND body_opt_in AND fit IS NOT NULL;
