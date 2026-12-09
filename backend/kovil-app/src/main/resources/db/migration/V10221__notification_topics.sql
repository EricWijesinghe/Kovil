SET lock_timeout = '3s';

-- Per-topic switches for the in-app Chat and Community notices. Default on, matching the service rule.
ALTER TABLE notification_preference
    ADD COLUMN chat_enabled      BOOLEAN NOT NULL DEFAULT TRUE,
    ADD COLUMN community_enabled BOOLEAN NOT NULL DEFAULT TRUE;
