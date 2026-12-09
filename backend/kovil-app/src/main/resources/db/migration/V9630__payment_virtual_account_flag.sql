-- V9630: virtual account (bank transfer) is phase 2. Flag row exists so ops can see it; off by default.
INSERT INTO feature_flag (key, enabled, rollout_pct, kill_switch)
VALUES ('payment.virtual_account', FALSE, 100, FALSE)
ON CONFLICT (key) DO NOTHING;
