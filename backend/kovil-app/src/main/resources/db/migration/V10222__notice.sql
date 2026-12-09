-- A-23: consumer and seller notices. Published rows are immutable; there is no draft state in MVP.
SET lock_timeout = '3s';

CREATE TABLE notice (
    id             BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    public_id      UUID        NOT NULL UNIQUE DEFAULT gen_random_uuid(),
    audience       TEXT        NOT NULL CHECK (audience IN ('CONSUMER', 'SELLER')),
    title          TEXT        NOT NULL CHECK (char_length(title) BETWEEN 1 AND 200),
    body           TEXT        NOT NULL CHECK (char_length(body) BETWEEN 1 AND 5000),
    in_app         BOOLEAN     NOT NULL DEFAULT TRUE,
    created_by     BIGINT      NOT NULL REFERENCES users(id),
    published_at   TIMESTAMPTZ NOT NULL DEFAULT now()
);
CREATE INDEX notice_audience_published ON notice (audience, published_at DESC);

ALTER TABLE notify_inbox DROP CONSTRAINT notify_inbox_kind_check;
ALTER TABLE notify_inbox ADD CONSTRAINT notify_inbox_kind_check
    CHECK (kind IN ('ORDER', 'QNA_ANSWER', 'DEAL', 'FOLLOWED_SHOP', 'REFUND', 'NOTICE'));
