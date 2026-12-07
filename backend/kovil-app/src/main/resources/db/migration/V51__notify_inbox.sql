SET lock_timeout = '3s';

-- In-app notification inbox. Rows are written only after consent is checked (MARKETING kinds).
CREATE TABLE notify_inbox (
    id          UUID        PRIMARY KEY,
    user_id     BIGINT      NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    kind        TEXT        NOT NULL CHECK (kind IN ('ORDER', 'QNA_ANSWER', 'DEAL', 'FOLLOWED_SHOP')),
    category    TEXT        NOT NULL CHECK (category IN ('SERVICE', 'MARKETING')),
    title       TEXT        NOT NULL CHECK (char_length(title) BETWEEN 1 AND 200),
    body        TEXT        NOT NULL DEFAULT '' CHECK (char_length(body) <= 1000),
    deep_link   TEXT        CHECK (deep_link IS NULL OR (deep_link LIKE '/%' AND deep_link NOT LIKE '//%')),
    created_at  TIMESTAMPTZ NOT NULL DEFAULT now(),
    read_at     TIMESTAMPTZ
);
-- Newest-first paging per user; partial index keeps the bell badge count cheap.
CREATE INDEX notify_inbox_user_id_desc ON notify_inbox (user_id, id DESC);
CREATE INDEX notify_inbox_unread ON notify_inbox (user_id) WHERE read_at IS NULL;

-- Customer self-service permission is not needed: endpoints are isAuthenticated() and scoped to the caller.
