-- V43: payout COMPLETED status from provider poll, and recon_break for ledger vs Toss settlement (F08-05).
-- Forward-only. Provider state is advisory until a human resolves an OPEN break.
SET lock_timeout = '3s';

ALTER TABLE payout DROP CONSTRAINT IF EXISTS payout_status_check;
ALTER TABLE payout ADD CONSTRAINT payout_status_check
    CHECK (status IN ('PROPOSED','APPROVED','SENT','COMPLETED','FAILED','REJECTED'));

CREATE TABLE recon_break (
    id           UUID        PRIMARY KEY,
    business_day DATE        NOT NULL,                      -- Asia/Seoul sale day
    kind         TEXT        NOT NULL CHECK (kind IN ('PG_TOTAL_MISMATCH')),
    ledger_krw   BIGINT      NOT NULL,
    provider_krw BIGINT      NOT NULL,
    delta_krw    BIGINT      GENERATED ALWAYS AS (provider_krw - ledger_krw) STORED,
    status       TEXT        NOT NULL DEFAULT 'OPEN' CHECK (status IN ('OPEN','RESOLVED')),
    detected_at  TIMESTAMPTZ NOT NULL DEFAULT now(),
    resolved_at  TIMESTAMPTZ,
    resolved_by  BIGINT      REFERENCES users(id),
    note         TEXT,
    CONSTRAINT recon_break_day_kind_uk UNIQUE (business_day, kind),
    CONSTRAINT recon_break_resolution CHECK (status = 'OPEN' OR resolved_at IS NOT NULL)
);
CREATE INDEX recon_break_status_idx ON recon_break (status, business_day DESC);
