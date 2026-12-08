-- Admin notices (A-23) and recommendation settings (A-24).
CREATE TABLE admin_notice (
    id              UUID        PRIMARY KEY,
    audience        TEXT        NOT NULL CHECK (audience IN ('CONSUMER', 'SELLER')),
    title_ko        TEXT        NOT NULL CHECK (char_length(title_ko) BETWEEN 1 AND 120),
    body_ko         TEXT        NOT NULL CHECK (char_length(body_ko) BETWEEN 1 AND 2000),
    title_en        TEXT,
    body_en         TEXT,
    created_by      BIGINT      NOT NULL REFERENCES users(id),
    created_at      TIMESTAMPTZ NOT NULL DEFAULT now()
);
CREATE INDEX admin_notice_recent ON admin_notice (audience, created_at DESC);

-- Singleton row. Weights w1..w4 (preference, season, newest, popularity) must sum to 1.
CREATE TABLE reco_settings (
    id                      SMALLINT    PRIMARY KEY CHECK (id = 1),
    w_preference            NUMERIC(4,3) NOT NULL CHECK (w_preference BETWEEN 0 AND 1),
    w_season                NUMERIC(4,3) NOT NULL CHECK (w_season BETWEEN 0 AND 1),
    w_newest                NUMERIC(4,3) NOT NULL CHECK (w_newest BETWEEN 0 AND 1),
    w_popularity            NUMERIC(4,3) NOT NULL CHECK (w_popularity BETWEEN 0 AND 1),
    explore_ratio           NUMERIC(4,3) NOT NULL CHECK (explore_ratio BETWEEN 0 AND 1),
    new_product_days        INT         NOT NULL CHECK (new_product_days BETWEEN 1 AND 30),
    same_seller_consecutive INT         NOT NULL CHECK (same_seller_consecutive BETWEEN 1 AND 5),
    popularity_cap_pct      NUMERIC(4,3) NOT NULL CHECK (popularity_cap_pct BETWEEN 0.5 AND 1),
    updated_by              BIGINT      REFERENCES users(id),
    updated_at              TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT reco_weights_sum CHECK (w_preference + w_season + w_newest + w_popularity = 1)
);
INSERT INTO reco_settings (id, w_preference, w_season, w_newest, w_popularity, explore_ratio,
                           new_product_days, same_seller_consecutive, popularity_cap_pct)
VALUES (1, 0.400, 0.200, 0.200, 0.200, 0.200, 7, 2, 0.950);

INSERT INTO permission (code, description) VALUES
    ('notice:admin:write', 'Publish consumer and seller notices'),
    ('notice:admin:read',  'Read published notices'),
    ('reco:admin:read',    'Read recommendation weights and exploration settings'),
    ('reco:admin:write',   'Change recommendation weights and exploration settings')
ON CONFLICT (code) DO NOTHING;

INSERT INTO role_permission (role, permission) VALUES
    ('ADMIN',     'notice:admin:read'),
    ('ADMIN',     'notice:admin:write'),
    ('ADMIN',     'reco:admin:read'),
    ('ADMIN',     'reco:admin:write'),
    ('DEVELOPER', 'notice:admin:read'),
    ('DEVELOPER', 'notice:admin:write'),
    ('DEVELOPER', 'reco:admin:read'),
    ('DEVELOPER', 'reco:admin:write')
ON CONFLICT DO NOTHING;
