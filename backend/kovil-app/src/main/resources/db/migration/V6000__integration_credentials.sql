-- Control center integrations (spec 2.18). Non-secret values live in system_settings like every other
-- setting. Secret values live only in integration_secret, encrypted with FieldCipher (AES-256-GCM).
-- Secret writes travel through change_request; the proposed value is the envelope, never plaintext.

-- Seeded so change_request (FK to system_settings) and settings writes resolve for every key.
INSERT INTO system_settings (key, value, critical) VALUES
    ('integrations.toss.enabled',          'true',   TRUE),
    ('integrations.toss.mode',             '"test"', TRUE),
    ('integrations.toss.client_key',       '""',     TRUE),
    ('integrations.toss.secret_key',       '""',     TRUE),
    ('integrations.toss.webhook_secret',   '""',     TRUE),
    ('integrations.solapi.enabled',        'true',   TRUE),
    ('integrations.solapi.api_key',        '""',     TRUE),
    ('integrations.solapi.api_secret',     '""',     TRUE),
    ('integrations.solapi.sender',         '""',     TRUE),
    ('integrations.solapi.pf_id',          '""',     TRUE),
    ('integrations.solapi.template_codes', '{}',     TRUE),
    ('integrations.juso.enabled',          'true',   TRUE),
    ('integrations.juso.confm_key',        '""',     TRUE),
    ('integrations.maps.enabled',          'true',   TRUE),
    ('integrations.maps.kakao_api_key',    '""',     TRUE)
ON CONFLICT (key) DO NOTHING;

CREATE TABLE integration_secret (
    setting_key  TEXT        PRIMARY KEY REFERENCES system_settings(key),
    envelope     BYTEA,
    last4        TEXT,
    version      INT         NOT NULL DEFAULT 0 CHECK (version >= 0),
    updated_at   TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_by   BIGINT      REFERENCES users(id)
);

-- Last Test-connection result per vendor. Messages are fixed strings, never provider bodies.
CREATE TABLE integration_status (
    vendor       TEXT        PRIMARY KEY CHECK (vendor IN ('toss', 'solapi', 'juso', 'maps')),
    last_ok      BOOLEAN     NOT NULL,
    last_message TEXT        NOT NULL,
    checked_at   TIMESTAMPTZ NOT NULL,
    checked_by   BIGINT      REFERENCES users(id)
);
