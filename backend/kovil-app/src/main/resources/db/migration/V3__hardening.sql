-- Security review follow-ups: OTP country allowlist and global send cap.
INSERT INTO system_settings (key, value, critical) VALUES
    ('otp.allowedCountryCodes', '[82]', TRUE),   -- add e.g. 977, 94, 84 to allow SMS to home-country numbers
    ('otp.globalMaxPerHour',    '3000', TRUE),
    ('orders.maxOpenPerUser',   '3',    TRUE);
