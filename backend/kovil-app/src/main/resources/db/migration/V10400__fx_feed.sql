-- Daily display rates from Frankfurter (ECB reference rates, no key). fx.source replaces the unused
-- 'ecos' choice; fx.fallback_rates holds admin-entered KRW-per-unit rates used when the feed is stale.
-- Display only: checkout is always KRW and never reads these rows.
ALTER TABLE fx_rates DROP CONSTRAINT IF EXISTS fx_rates_source_check;
UPDATE fx_rates SET source = 'FRANKFURTER' WHERE source = 'ECOS';
ALTER TABLE fx_rates ADD CONSTRAINT fx_rates_source_check CHECK (source IN ('FRANKFURTER', 'MANUAL'));

UPDATE system_settings SET value = '"disabled"'
 WHERE key = 'fx.source' AND value NOT IN ('"disabled"', '"frankfurter"');

INSERT INTO system_settings (key, value, critical) VALUES
    ('fx.fallback_rates', '{}', TRUE)
ON CONFLICT (key) DO NOTHING;
