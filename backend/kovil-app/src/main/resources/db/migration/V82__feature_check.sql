-- Self-test ledger for ADR-028 enable gate. Enabling a feature flag requires one ok=true row for its key.
CREATE TABLE feature_check (
    id      BIGSERIAL   PRIMARY KEY,
    key     TEXT        NOT NULL CHECK (key ~ '^[a-z][a-z0-9_]*(\.[a-z0-9_]+)+$'),
    ran_at  TIMESTAMPTZ NOT NULL DEFAULT now(),
    ok      BOOLEAN     NOT NULL,
    actor   BIGINT      NOT NULL REFERENCES users(id)
);

CREATE INDEX feature_check_key_ok_idx ON feature_check (key, ran_at DESC) WHERE ok;

-- Ops keys (control-center spec 2.16-2.17, 2.3, 2.7, 2.11). Seeded so the console can write them.
INSERT INTO system_settings (key, value, critical) VALUES
    ('ops.maintenance_on',           'false',           TRUE),
    ('ops.maintenance_message',      '""',              TRUE),
    ('ops.maintenance_allow_roles',  '["DEVELOPER"]',   TRUE),
    ('ops.read_only_mode',           'false',           TRUE),
    ('ops.disabled_features',        '[]',              TRUE),
    ('app.min_version.customer_ios',     '"1.0.0"',     TRUE),
    ('app.min_version.customer_android', '"1.0.0"',     TRUE),
    ('app.min_version.customer_web',     '"1.0.0"',     TRUE),
    ('app.force_update_mode',        '"soft"',          TRUE),
    ('checkout.enabled',             'true',            TRUE),
    ('ads.enabled',                  'false',           TRUE),
    ('ai.enabled',                   'false',           TRUE),
    ('notify.push.enabled',          'true',            TRUE),
    ('notify.alimtalk.enabled',      'true',            TRUE)
ON CONFLICT (key) DO NOTHING;
