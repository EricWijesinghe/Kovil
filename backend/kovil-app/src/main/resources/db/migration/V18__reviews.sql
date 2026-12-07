-- V18: product reviews (P5, E12 F12-03). Forward-only.
-- Aggregates live in product_review_stats and move in the same transaction as every review write.
SET lock_timeout = '3s';

CREATE TABLE review (
    id              BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    public_id       UUID DEFAULT gen_random_uuid()        NOT NULL UNIQUE,                 -- UUIDv7 set by the app
    product_id      BIGINT      NOT NULL REFERENCES products(id) ON DELETE CASCADE,
    user_id         BIGINT      NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    order_id        UUID        NOT NULL REFERENCES orders(id),  -- verified purchase proof at write time
    rating          SMALLINT    NOT NULL CHECK (rating BETWEEN 1 AND 5),
    fit             TEXT        CHECK (fit IN ('SMALL','TRUE_TO_SIZE','LARGE')),
    height_cm       SMALLINT    CHECK (height_cm BETWEEN 100 AND 250),
    weight_kg       SMALLINT    CHECK (weight_kg BETWEEN 25 AND 300),
    body_opt_in     BOOLEAN     NOT NULL DEFAULT FALSE,
    title           TEXT        CHECK (char_length(title) <= 100),
    body            TEXT        NOT NULL DEFAULT '' CHECK (char_length(body) <= 2000),
    status          TEXT        NOT NULL DEFAULT 'PUBLISHED' CHECK (status IN ('PUBLISHED','HIDDEN')),
    moderation_note TEXT        CHECK (char_length(moderation_note) <= 500),
    helpful_count   INT         NOT NULL DEFAULT 0 CHECK (helpful_count >= 0),
    seller_reply    TEXT        CHECK (char_length(seller_reply) <= 1000),
    seller_reply_at TIMESTAMPTZ,
    created_at      TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at      TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT review_one_per_user UNIQUE (product_id, user_id),
    CONSTRAINT review_body_metrics CHECK (body_opt_in OR (height_cm IS NULL AND weight_kg IS NULL)),
    CONSTRAINT review_reply_pair CHECK ((seller_reply IS NULL) = (seller_reply_at IS NULL))
);
CREATE INDEX review_product_feed ON review (product_id, id DESC) WHERE status = 'PUBLISHED';
CREATE INDEX review_user ON review (user_id, id DESC);

-- One helpful vote per user per review (PK enforces it).
CREATE TABLE review_vote (
    review_id  BIGINT      NOT NULL REFERENCES review(id) ON DELETE CASCADE,
    user_id    BIGINT      NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    PRIMARY KEY (review_id, user_id)
);

CREATE TABLE review_report (
    id           BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    public_id    UUID DEFAULT gen_random_uuid()        NOT NULL UNIQUE,
    review_id    BIGINT      NOT NULL REFERENCES review(id) ON DELETE CASCADE,
    reporter_id  BIGINT      NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    reason       TEXT        NOT NULL CHECK (reason IN ('SPAM','ABUSE','FAKE','PERSONAL_INFO','OTHER')),
    detail       TEXT        CHECK (char_length(detail) <= 500),
    status       TEXT        NOT NULL DEFAULT 'OPEN' CHECK (status IN ('OPEN','UPHELD','DISMISSED')),
    resolved_by  BIGINT      REFERENCES users(id),
    resolved_at  TIMESTAMPTZ,
    created_at   TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT review_report_one_per_reporter UNIQUE (review_id, reporter_id),
    CONSTRAINT review_report_resolution CHECK ((status = 'OPEN') = (resolved_at IS NULL))
);
CREATE INDEX review_report_open ON review_report (created_at, id) WHERE status = 'OPEN';

-- Per-product aggregates over PUBLISHED reviews. Written only with deltas, inside the review tx.
CREATE TABLE product_review_stats (
    product_id       BIGINT PRIMARY KEY REFERENCES products(id) ON DELETE CASCADE,
    review_count     INT    NOT NULL DEFAULT 0 CHECK (review_count >= 0),
    rating_sum       BIGINT NOT NULL DEFAULT 0 CHECK (rating_sum >= 0),
    fit_small        INT    NOT NULL DEFAULT 0 CHECK (fit_small >= 0),
    fit_true_to_size INT    NOT NULL DEFAULT 0 CHECK (fit_true_to_size >= 0),
    fit_large        INT    NOT NULL DEFAULT 0 CHECK (fit_large >= 0),
    CONSTRAINT product_review_stats_rating_bound CHECK (rating_sum <= 5 * review_count)
);

INSERT INTO permission (code, description) VALUES
    ('review:write',       'Write, edit and delete own product reviews; vote and report reviews'),
    ('review:moderate',    'Staff: hide or restore reviews and resolve abuse reports'),
    ('seller:review:reply','Seller: reply to reviews of own products')
ON CONFLICT (code) DO NOTHING;

INSERT INTO role_permission (role, permission) VALUES
    ('CUSTOMER', 'review:write'),
    ('STAFF',    'review:moderate'),
    ('ADMIN',    'review:moderate'),
    ('SELLER',   'seller:review:reply')
ON CONFLICT (role, permission) DO NOTHING;
