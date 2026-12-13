-- Developer setup cards: Turnstile, translation, email sender, object storage, push and delivery
-- tracking join the integration store. Rows are seeded so change_request (FK to system_settings),
-- the secret FK and the setup-card first save resolve. Secret values live only in integration_secret.
INSERT INTO system_settings (key, value, critical) VALUES
    ('integrations.turnstile.enabled',           'true',   TRUE),
    ('integrations.turnstile.site_key',          '""',     TRUE),
    ('integrations.turnstile.secret_key',        '""',     TRUE),
    ('integrations.translation.enabled',         'true',   TRUE),
    ('integrations.translation.provider',        '"none"', TRUE),
    ('integrations.translation.api_key',         '""',     TRUE),
    ('integrations.email.enabled',               'true',   TRUE),
    ('integrations.email.from',                  '""',     TRUE),
    ('integrations.email.reply_to',              '""',     TRUE),
    ('integrations.email.configuration_set',     '""',     TRUE),
    ('integrations.storage.enabled',             'true',   TRUE),
    ('integrations.storage.public_base_url',     '""',     TRUE),
    ('integrations.push.enabled',                'true',   TRUE),
    ('integrations.push.access_token',           '""',     TRUE),
    ('integrations.delivery_tracker.enabled',    'true',   TRUE),
    ('integrations.delivery_tracker.client_id',  '""',     TRUE),
    ('integrations.delivery_tracker.client_secret', '""',  TRUE),
    -- Earlier vendors whose rows were never seeded (secret FK and change requests need them).
    ('integrations.google_login.ios_client_id',  '""',     TRUE),
    ('integrations.google_login.android_client_id', '""',  TRUE)
ON CONFLICT (key) DO NOTHING;

-- V6000 limited Test-connection rows to the first four vendors, so testing a login vendor failed.
ALTER TABLE integration_status DROP CONSTRAINT IF EXISTS integration_status_vendor_check;
ALTER TABLE integration_status ADD CONSTRAINT integration_status_vendor_check
    CHECK (vendor IN ('toss', 'solapi', 'juso', 'maps', 'kakao_login', 'google_login',
                      'apple_login', 'turnstile', 'translation', 'email', 'storage', 'push',
                      'delivery_tracker'));
