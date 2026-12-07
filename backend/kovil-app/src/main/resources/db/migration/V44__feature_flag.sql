-- V44: feature flags (ADR-028). OpenFeature DB provider reads this table through a 30 s cache.
-- Kill switch on = feature forced off regardless of enabled/rollout/targeting.
SET lock_timeout = '3s';

CREATE TABLE feature_flag (
    key             TEXT PRIMARY KEY CHECK (key ~ '^[a-z][a-z0-9_]*(\.[a-z0-9_]+)+$'),  -- area.feature
    enabled         BOOLEAN     NOT NULL DEFAULT FALSE,
    rollout_pct     SMALLINT    NOT NULL DEFAULT 100 CHECK (rollout_pct BETWEEN 0 AND 100),
    target_roles    TEXT[]      NOT NULL DEFAULT '{}'
                    CHECK (target_roles <@ ARRAY['DEVELOPER','ADMIN','STAFF','SELLER','CUSTOMER']::TEXT[]),
    target_locales  TEXT[]      NOT NULL DEFAULT '{}',   -- empty = every locale
    kill_switch     BOOLEAN     NOT NULL DEFAULT FALSE,
    updated_by      BIGINT REFERENCES users(id),
    updated_at      TIMESTAMPTZ NOT NULL DEFAULT now()
);

INSERT INTO permission (code, description) VALUES
    ('flag:read',  'List feature flags'),
    ('flag:write', 'Create or change feature flags and kill switches (DEVELOPER only)');

INSERT INTO role_permission (role, permission) VALUES
    ('DEVELOPER', 'flag:read'),
    ('DEVELOPER', 'flag:write');

-- Kill switches (ADR-028) start disengaged; ai.claude.enabled is off by default (ADR disclosure gate).
INSERT INTO feature_flag (key, enabled, rollout_pct, kill_switch) VALUES
    ('kill.payments',      TRUE,  100, FALSE),
    ('kill.payouts',       TRUE,  100, FALSE),
    ('kill.sms',           TRUE,  100, FALSE),
    ('kill.ads',           TRUE,  100, FALSE),
    ('kill.ai',            TRUE,  100, FALSE),
    ('kill.search_vendor', TRUE,  100, FALSE),
    ('ai.claude.enabled',  FALSE, 100, FALSE);
