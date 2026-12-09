-- Points admin (A-12, A-13). Policy row 1 overrides the config defaults. Manual grants and reclaims
-- are keyed by a client request id: the journal's source key is 'admin:<id>', so a replayed
-- request posts nothing. Forward-only.
INSERT INTO permission (code, description) VALUES
    ('points:admin', 'Edit point policy, grant or reclaim member points (ADMIN)')
ON CONFLICT (code) DO NOTHING;

INSERT INTO role_permission (role, permission) VALUES
    ('ADMIN', 'points:admin')
ON CONFLICT (role, permission) DO NOTHING;

ALTER TABLE points_journal DROP CONSTRAINT points_journal_kind_check;
ALTER TABLE points_journal ADD CONSTRAINT points_journal_kind_check CHECK (kind IN
    ('EARN_PURCHASE','EARN_CHECKIN','EARN_REFERRAL','SPEND_CHECKOUT','EXPIRE','REVERSE_EARN','RESTORE_SPEND',
     'EARN_PRICE_PROTECTION','EARN_REVIEW','EARN_OOTD','EARN_COMMENT','EARN_ADMIN'));

CREATE TABLE points_policy (
    id                  SMALLINT    PRIMARY KEY CHECK (id = 1),
    review_text_points  BIGINT      NOT NULL CHECK (review_text_points BETWEEN 0 AND 100000),
    review_photo_points BIGINT      NOT NULL CHECK (review_photo_points BETWEEN 0 AND 100000),
    ootd_points         BIGINT      NOT NULL CHECK (ootd_points BETWEEN 0 AND 100000),
    comment_points      BIGINT      NOT NULL CHECK (comment_points BETWEEN 0 AND 100000),
    comment_daily_max   INT         NOT NULL CHECK (comment_daily_max BETWEEN 0 AND 1000),
    validity_months     INT         NOT NULL CHECK (validity_months BETWEEN 1 AND 60),
    updated_by          BIGINT,
    updated_at          TIMESTAMPTZ NOT NULL DEFAULT now()
);

-- Defaults follow spec 2.14 (review 100 / photo 500, OOTD 1,000, comment 10 a day 10, valid 12 months).
INSERT INTO points_policy (id, review_text_points, review_photo_points, ootd_points, comment_points,
                          comment_daily_max, validity_months)
VALUES (1, 100, 500, 1000, 10, 10, 12);

CREATE TABLE points_admin_action (
    id          UUID        PRIMARY KEY,
    user_id     BIGINT      NOT NULL REFERENCES users(id),
    action      TEXT        NOT NULL CHECK (action IN ('GRANT', 'RECLAIM')),
    points      BIGINT      NOT NULL CHECK (points > 0),
    reason      TEXT        NOT NULL CHECK (char_length(reason) BETWEEN 1 AND 500),
    actor_id    BIGINT      NOT NULL REFERENCES users(id),
    created_at  TIMESTAMPTZ NOT NULL DEFAULT now()
);
CREATE INDEX points_admin_action_user ON points_admin_action (user_id, created_at DESC);
