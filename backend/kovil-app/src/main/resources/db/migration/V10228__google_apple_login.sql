-- Google and Apple OIDC sign-in (고-02). The app sends the native id_token; the server verifies it
-- against the provider JWKS. Dormant until the control center enables the vendor and stores client_id.

ALTER TABLE login_events DROP CONSTRAINT IF EXISTS login_events_method_check;
ALTER TABLE login_events ADD CONSTRAINT login_events_method_check
    CHECK (method IN ('PASSWORD', 'EMAIL_OTP', 'PHONE_OTP', 'TOTP', 'REFRESH', 'PASSKEY', 'KAKAO_OIDC',
                      'GOOGLE_OIDC', 'APPLE_OIDC'));

ALTER TABLE user_social_identity DROP CONSTRAINT IF EXISTS user_social_identity_provider_check;
ALTER TABLE user_social_identity ADD CONSTRAINT user_social_identity_provider_check
    CHECK (provider IN ('KAKAO', 'GOOGLE', 'APPLE'));

INSERT INTO system_settings (key, value, critical) VALUES
    ('integrations.google_login.enabled',   'false', TRUE),
    ('integrations.google_login.client_id', '""',    TRUE),
    ('integrations.apple_login.enabled',    'false', TRUE),
    ('integrations.apple_login.client_id',  '""',    TRUE)
ON CONFLICT (key) DO NOTHING;
