-- Toss payout (지급대행) keys, control-center managed (spec 2.18). Secret kinds, so values live only in
-- integration_secret. Seeded so change_request and the secret FK resolve, like V6000.
INSERT INTO system_settings (key, value, critical) VALUES
    ('integrations.toss.payout_secret_key',   '""', TRUE),
    ('integrations.toss.payout_security_key', '""', TRUE)
ON CONFLICT (key) DO NOTHING;
