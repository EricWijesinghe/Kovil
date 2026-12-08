-- V3035: admin language expansion (ADM-18). Declared nationality drives the signup-share dashboard;
-- translation review uploads are stored per locale and key, validated against the pending fragments.
SET lock_timeout = '3s';

ALTER TABLE users
    ADD COLUMN nationality_code TEXT CHECK (nationality_code ~ '^[A-Z]{2}$');

-- Declared nationality only: rows with NULL nationality are never aggregated.
CREATE TABLE daily_signup_nationality (
    day              DATE   NOT NULL,
    nationality_code TEXT   NOT NULL CHECK (nationality_code ~ '^[A-Z]{2}$'),
    signups          BIGINT NOT NULL CHECK (signups >= 0),
    PRIMARY KEY (day, nationality_code)
);

CREATE TABLE translation_review (
    locale          TEXT        NOT NULL CHECK (locale ~ '^[a-z]{2}$'),
    key_path        TEXT        NOT NULL CHECK (length(key_path) BETWEEN 1 AND 200),
    translated_text TEXT        NOT NULL CHECK (length(translated_text) BETWEEN 1 AND 2000),
    reviewed_at     TIMESTAMPTZ NOT NULL DEFAULT now(),
    PRIMARY KEY (locale, key_path)
);

INSERT INTO permission (code, description) VALUES
    ('translation:review:write', 'Console: upload translation review CSV for pending locale keys')
ON CONFLICT (code) DO NOTHING;

INSERT INTO role_permission (role, permission) VALUES
    ('ADMIN',     'translation:review:write'),
    ('DEVELOPER', 'translation:review:write')
ON CONFLICT (role, permission) DO NOTHING;
