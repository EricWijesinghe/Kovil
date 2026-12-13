-- C-15 / c-pwa-a2hs: web push for the installed PWA (VAPID, RFC 8030/8291/8292).
CREATE TABLE web_push_subscription (
    id           BIGINT      GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    user_id      BIGINT      NOT NULL REFERENCES users(id),
    endpoint     TEXT        NOT NULL UNIQUE CHECK (endpoint LIKE 'https://%' AND length(endpoint) <= 1024),
    p256dh       TEXT        NOT NULL,
    auth         TEXT        NOT NULL,
    locale       TEXT        NOT NULL DEFAULT 'en',
    created_at   TIMESTAMPTZ NOT NULL DEFAULT now(),
    last_seen_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    revoked_at   TIMESTAMPTZ
);
CREATE INDEX web_push_subscription_live ON web_push_subscription (user_id) WHERE revoked_at IS NULL;
