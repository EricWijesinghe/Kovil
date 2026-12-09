-- A-24: recommendation weights and exploration settings. Singleton row (id = 1).
CREATE TABLE reco_weights (
    id                 SMALLINT PRIMARY KEY CHECK (id = 1),
    preference         NUMERIC(4, 3) NOT NULL CHECK (preference BETWEEN 0 AND 1),
    season             NUMERIC(4, 3) NOT NULL CHECK (season BETWEEN 0 AND 1),
    recency            NUMERIC(4, 3) NOT NULL CHECK (recency BETWEEN 0 AND 1),
    popularity         NUMERIC(4, 3) NOT NULL CHECK (popularity BETWEEN 0 AND 1),
    CHECK (ABS(preference + season + recency + popularity - 1) < 0.001),
    explore_every      INTEGER NOT NULL CHECK (explore_every BETWEEN 2 AND 20),
    new_exposure_days  INTEGER NOT NULL CHECK (new_exposure_days BETWEEN 1 AND 30),
    updated_by         BIGINT,
    updated_at         TIMESTAMPTZ NOT NULL DEFAULT now()
);

INSERT INTO reco_weights (id, preference, season, recency, popularity, explore_every, new_exposure_days)
VALUES (1, 0.400, 0.200, 0.200, 0.200, 5, 7);

INSERT INTO permission (code, description) VALUES
    ('reco:manage', 'Tune home recommendation weights, exploration tiles and new-product exposure')
ON CONFLICT (code) DO NOTHING;

INSERT INTO role_permission (role, permission) VALUES
    ('DEVELOPER', 'reco:manage'),
    ('ADMIN',     'reco:manage')
ON CONFLICT (role, permission) DO NOTHING;
