-- C-12 style survey: one answer row per member. Lists are comma-joined codes validated in Java.
CREATE TABLE style_survey (
    user_id         BIGINT      PRIMARY KEY REFERENCES users(id),
    styles          TEXT        NOT NULL,
    categories      TEXT        NOT NULL DEFAULT '',
    size_system     TEXT        CHECK (size_system IS NULL OR size_system IN ('US','EU','UK','JP')),
    size            TEXT        CHECK (size IS NULL OR length(size) BETWEEN 1 AND 12),
    budget_min_krw  BIGINT      CHECK (budget_min_krw IS NULL OR budget_min_krw >= 0),
    budget_max_krw  BIGINT      CHECK (budget_max_krw IS NULL OR budget_max_krw >= 0),
    completed_at    TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at      TIMESTAMPTZ NOT NULL DEFAULT now(),
    CHECK ((budget_min_krw IS NULL) = (budget_max_krw IS NULL)),
    CHECK (budget_min_krw IS NULL OR budget_min_krw <= budget_max_krw)
);

-- Welcome coupon for completing the style survey (C-13). Fixed id so promo can issue it by constant.
-- shortcut: fixed end date instead of a per-user 30-day window, add a relative expiry when promo supports it.
INSERT INTO promo_coupon (id, code_hash, name, funding, kind, percent, cap_krw, min_spend_krw,
                          starts_at, ends_at, per_user_limit)
VALUES ('0196f000-0000-7000-8000-00000000c013',
        encode(sha256(convert_to('KOVIL-STYLE-SURVEY-WELCOME', 'UTF8')), 'hex'),
        'Style survey welcome: 20% off first order', 'PLATFORM', 'PERCENT', 20, 20000, 0,
        '2026-01-01T00:00:00Z', '2030-12-31T23:59:59Z', 1)
ON CONFLICT (id) DO NOTHING;

INSERT INTO permission (code, description) VALUES
    ('survey:use', 'Submit and read own style survey answers')
ON CONFLICT (code) DO NOTHING;

INSERT INTO role_permission (role, permission) VALUES
    ('CUSTOMER',  'survey:use'),
    ('DEVELOPER', 'survey:use')
ON CONFLICT (role, permission) DO NOTHING;
