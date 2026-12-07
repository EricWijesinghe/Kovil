-- V49: fit profile (E-fit). Opt-in body metrics sealed with shared FieldCipher; usual sizes per category.
-- Forward-only. Owner-only access is enforced in the app by filtering every query on user_id.
SET lock_timeout = '3s';

CREATE TABLE fit_profile (
    user_id      BIGINT      PRIMARY KEY REFERENCES users(id) ON DELETE CASCADE,
    body_opt_in  BOOLEAN     NOT NULL DEFAULT FALSE,
    height_enc   BYTEA,                                        -- FieldCipher envelope, only when opted in
    weight_enc   BYTEA,
    body_shape   TEXT        CHECK (body_shape IN ('SLIM','AVERAGE','ATHLETIC','CURVY','PLUS')),
    updated_at   TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT fit_profile_metrics_opt_in CHECK (body_opt_in OR (height_enc IS NULL AND weight_enc IS NULL))
);

CREATE TABLE fit_usual_size (
    user_id     BIGINT NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    category_id BIGINT NOT NULL REFERENCES categories(id) ON DELETE CASCADE,
    size        TEXT   NOT NULL CHECK (char_length(size) BETWEEN 1 AND 20),
    PRIMARY KEY (user_id, category_id)
);

INSERT INTO permission (code, description) VALUES
    ('fit:manage', 'Read and write the caller''s own fit profile and size recommendations')
ON CONFLICT (code) DO NOTHING;

INSERT INTO role_permission (role, permission) VALUES
    ('CUSTOMER', 'fit:manage'),
    ('SELLER',   'fit:manage')
ON CONFLICT (role, permission) DO NOTHING;
