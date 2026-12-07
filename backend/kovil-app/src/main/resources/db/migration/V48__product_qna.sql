-- V48: product Q&A (buyer questions, seller answers, staff moderation). Forward-only.
SET lock_timeout = '3s';

CREATE TABLE product_question (
    id              BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    public_id       UUID DEFAULT gen_random_uuid()        NOT NULL UNIQUE,                 -- UUIDv7 set by the app
    product_id      BIGINT      NOT NULL REFERENCES products(id) ON DELETE CASCADE,
    asker_id        BIGINT      NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    is_secret       BOOLEAN     NOT NULL DEFAULT FALSE,
    body            TEXT        NOT NULL CHECK (char_length(body) BETWEEN 1 AND 1000),
    status          TEXT        NOT NULL DEFAULT 'OPEN' CHECK (status IN ('OPEN','ANSWERED','HIDDEN')),
    answer          TEXT        CHECK (char_length(answer) BETWEEN 1 AND 2000),
    answered_by     BIGINT      REFERENCES users(id),
    answered_at     TIMESTAMPTZ,
    moderation_note TEXT        CHECK (char_length(moderation_note) <= 500),
    created_at      TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at      TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT product_question_answer_pair CHECK ((answer IS NULL) = (answered_at IS NULL)
                                                  AND (answer IS NULL) = (answered_by IS NULL)),
    CONSTRAINT product_question_status_answer CHECK (status <> 'ANSWERED' OR answer IS NOT NULL)
);
-- Public feed: visible (not hidden) questions of one product, newest first.
CREATE INDEX product_question_feed ON product_question (product_id, id DESC) WHERE status <> 'HIDDEN';
CREATE INDEX product_question_asker ON product_question (asker_id, id DESC);
CREATE INDEX product_question_open ON product_question (product_id, id DESC) WHERE status = 'OPEN';

INSERT INTO permission (code, description) VALUES
    ('qna:write',        'Ask questions on products and list own questions'),
    ('qna:moderate',     'Staff: hide or restore product questions'),
    ('seller:qna:answer','Seller: answer questions on own products')
ON CONFLICT (code) DO NOTHING;

INSERT INTO role_permission (role, permission) VALUES
    ('CUSTOMER', 'qna:write'),
    ('STAFF',    'qna:moderate'),
    ('ADMIN',    'qna:moderate'),
    ('SELLER',   'seller:qna:answer')
ON CONFLICT (role, permission) DO NOTHING;
