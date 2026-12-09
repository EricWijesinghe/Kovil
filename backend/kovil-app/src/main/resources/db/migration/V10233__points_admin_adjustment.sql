-- Manual grants and reclaims by staff. Each one posts a journal (EARN_ADMIN or REVERSE_EARN) keyed by its id.
ALTER TABLE points_journal DROP CONSTRAINT points_journal_kind_check;
ALTER TABLE points_journal ADD CONSTRAINT points_journal_kind_check CHECK (kind IN
    ('EARN_PURCHASE','EARN_CHECKIN','EARN_REFERRAL','SPEND_CHECKOUT','EXPIRE','REVERSE_EARN','RESTORE_SPEND',
     'EARN_PRICE_PROTECTION','EARN_REVIEW','EARN_OOTD','EARN_COMMENT','EARN_ADMIN'));

CREATE TABLE points_admin_adjustment (
    id          UUID        PRIMARY KEY,
    user_id     BIGINT      NOT NULL REFERENCES users(id),
    direction   TEXT        NOT NULL CHECK (direction IN ('GRANT','RECLAIM')),
    points      BIGINT      NOT NULL CHECK (points > 0),
    reason      TEXT        NOT NULL CHECK (char_length(reason) BETWEEN 1 AND 200),
    actor_id    BIGINT      NOT NULL REFERENCES users(id),
    created_at  TIMESTAMPTZ NOT NULL DEFAULT now()
);
CREATE INDEX points_admin_adjustment_user ON points_admin_adjustment (user_id, created_at DESC);
