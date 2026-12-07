SET lock_timeout = '3s';

-- One row per Expo push token (one per app install). Revoked on logout or DeviceNotRegistered.
CREATE TABLE user_device_token (
    id           BIGSERIAL   PRIMARY KEY,
    user_id      BIGINT      NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    platform     TEXT        NOT NULL CHECK (platform IN ('IOS', 'ANDROID')),
    expo_token   TEXT        NOT NULL UNIQUE
                 CHECK (expo_token ~ '^(Exponent|Expo)PushToken\[[A-Za-z0-9_-]{1,200}\]$'),
    locale       TEXT        NOT NULL DEFAULT 'ko',
    last_seen_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    revoked_at   TIMESTAMPTZ,
    created_at   TIMESTAMPTZ NOT NULL DEFAULT now()
);
CREATE INDEX user_device_token_active ON user_device_token (user_id) WHERE revoked_at IS NULL;

-- Expo ticket ids awaiting a receipt. Checked ~15 min after send; kept 24 h (Expo receipt window).
CREATE TABLE push_ticket (
    ticket_id        TEXT        PRIMARY KEY,
    device_token_id  BIGINT      NOT NULL REFERENCES user_device_token(id) ON DELETE CASCADE,
    created_at       TIMESTAMPTZ NOT NULL DEFAULT now()
);
CREATE INDEX push_ticket_created ON push_ticket (created_at);

-- AlimTalk is a delivery channel of notify_message too.
ALTER TABLE notify_message DROP CONSTRAINT IF EXISTS notify_message_channel_check;
ALTER TABLE notify_message ADD CONSTRAINT notify_message_channel_check
    CHECK (channel IN ('PUSH', 'ALIMTALK', 'SMS', 'EMAIL', 'INAPP'));
