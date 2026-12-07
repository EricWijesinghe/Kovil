-- V60: seller listing assistant (F17-06). Permission for sellers plus a feature flag gate.
-- Flag is off by default; no personal data leaves the region from this feature (ADR-037).
SET lock_timeout = '3s';

INSERT INTO permission (code, description) VALUES
    ('seller:assist:use', 'Use the seller listing assistant (draft copy, category, policy screen)');

INSERT INTO role_permission (role, permission) VALUES
    ('SELLER', 'seller:assist:use');

INSERT INTO feature_flag (key, enabled, rollout_pct, target_roles, kill_switch) VALUES
    ('ai.seller_assist', FALSE, 100, ARRAY['SELLER']::TEXT[], FALSE);
