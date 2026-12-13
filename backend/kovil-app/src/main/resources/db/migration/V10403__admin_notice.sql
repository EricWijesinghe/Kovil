-- Admin notices (A-23). Korean source text; translations are produced on preview, not stored.
SET lock_timeout = '3s';

CREATE TABLE admin_notice (
    id          BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    public_id   UUID        NOT NULL UNIQUE DEFAULT gen_random_uuid(),
    audience    TEXT        NOT NULL CHECK (audience IN ('CONSUMER', 'SELLER')),
    title       TEXT        NOT NULL CHECK (char_length(title) BETWEEN 1 AND 200),
    body        TEXT        NOT NULL CHECK (char_length(body) BETWEEN 1 AND 5000),
    inbox_copy  BOOLEAN     NOT NULL DEFAULT false,
    created_by  BIGINT      NOT NULL REFERENCES users(id),
    created_at  TIMESTAMPTZ NOT NULL DEFAULT now()
);
CREATE INDEX admin_notice_audience ON admin_notice (audience, id DESC);
