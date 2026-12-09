-- Kakao OIDC sign-in (고-02). Dormant until the DEVELOPER stores client_id and client_secret in the
-- control center; the sign-in button stays hidden while kakao_login is not configured.

ALTER TABLE login_events DROP CONSTRAINT IF EXISTS login_events_method_check;
ALTER TABLE login_events ADD CONSTRAINT login_events_method_check
    CHECK (method IN ('PASSWORD', 'EMAIL_OTP', 'PHONE_OTP', 'TOTP', 'REFRESH', 'PASSKEY', 'KAKAO_OIDC'));

-- Provider subject (Kakao "sub") to Kovil account. One account can hold several providers.
CREATE TABLE user_social_identity (
    provider    TEXT        NOT NULL CHECK (provider IN ('KAKAO')),
    subject     TEXT        NOT NULL,
    user_id     BIGINT      NOT NULL REFERENCES users (id),
    created_at  TIMESTAMPTZ NOT NULL DEFAULT now(),
    PRIMARY KEY (provider, subject)
);

CREATE INDEX user_social_identity_user_idx ON user_social_identity (user_id);

INSERT INTO system_settings (key, value, critical) VALUES
    ('integrations.kakao_login.enabled',       'false', TRUE),
    ('integrations.kakao_login.client_id',     '""',    TRUE),
    ('integrations.kakao_login.client_secret', '""',    TRUE)
ON CONFLICT (key) DO NOTHING;
