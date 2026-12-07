-- FX display: approximate home-currency prices. Display only; checkout is always KRW.
-- rate_micro = KRW per 1 unit of the currency, times 1,000,000 (no floating point money).
CREATE TABLE fx_rates (
    currency    TEXT        PRIMARY KEY CHECK (currency ~ '^[A-Z]{3}$'),
    rate_micro  BIGINT      NOT NULL CHECK (rate_micro > 0),
    as_of       DATE        NOT NULL,                  -- market date of the rate; staleness is judged from this
    fetched_at  TIMESTAMPTZ NOT NULL DEFAULT now(),
    source      TEXT        NOT NULL CHECK (source IN ('ECOS','MANUAL')),
    updated_by  BIGINT REFERENCES users(id)
);

INSERT INTO system_settings (key, value, critical) VALUES
    ('fx.enabled',        'true',       FALSE),   -- kill switch: hides every approximation
    ('fx.source',         '"disabled"', TRUE),    -- "disabled" or "ecos"; manual entry works either way
    ('fx.spread_bps',     '0',          TRUE),    -- markup on the rate; >0 makes foreign amounts smaller (conservative)
    ('fx.max_age_hours',  '96',         FALSE);   -- rates older than this (from their as-of date) hide the approximation
