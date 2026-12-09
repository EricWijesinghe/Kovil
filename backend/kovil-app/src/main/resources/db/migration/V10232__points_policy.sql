-- Admin-editable points policy (spec 2.14, admin Points menu). Singleton row; defaults match the yml defaults.
CREATE TABLE points_policy (
    id                  SMALLINT    PRIMARY KEY CHECK (id = 1),
    min_use_points      BIGINT      NOT NULL CHECK (min_use_points >= 1000),
    review_text_points  BIGINT      NOT NULL CHECK (review_text_points >= 0),
    review_photo_points BIGINT      NOT NULL CHECK (review_photo_points >= 0),
    review_min_chars    INTEGER     NOT NULL CHECK (review_min_chars >= 0),
    ootd_points         BIGINT      NOT NULL CHECK (ootd_points >= 0),
    comment_points      BIGINT      NOT NULL CHECK (comment_points >= 0),
    comment_daily_max   INTEGER     NOT NULL CHECK (comment_daily_max >= 0),
    reclaim_window_days INTEGER     NOT NULL CHECK (reclaim_window_days >= 0),
    expiry_months       INTEGER     NOT NULL CHECK (expiry_months BETWEEN 1 AND 36),
    updated_by          BIGINT      REFERENCES users(id),
    updated_at          TIMESTAMPTZ NOT NULL DEFAULT now()
);
INSERT INTO points_policy (id, min_use_points, review_text_points, review_photo_points, review_min_chars,
    ootd_points, comment_points, comment_daily_max, reclaim_window_days, expiry_months)
VALUES (1, 1000, 100, 500, 20, 1000, 10, 10, 30, 12);

INSERT INTO permission (code, description) VALUES
    ('points:admin:read',  'Staff: read points policy, totals and member points history'),
    ('points:admin:write', 'Admin: change points policy and grant or reclaim member points')
ON CONFLICT (code) DO NOTHING;
INSERT INTO role_permission (role, permission) VALUES
    ('STAFF',     'points:admin:read'),
    ('ADMIN',     'points:admin:read'),
    ('ADMIN',     'points:admin:write'),
    ('DEVELOPER', 'points:admin:read'),
    ('DEVELOPER', 'points:admin:write')
ON CONFLICT (role, permission) DO NOTHING;
