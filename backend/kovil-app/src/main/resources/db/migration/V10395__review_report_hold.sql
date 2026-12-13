SET lock_timeout = '3s';

-- Review reports: 30-day temporary hold, author appeal, "someone else's photo" reason (관-10, 공-04).
ALTER TABLE review_report DROP CONSTRAINT review_report_reason_check;
ALTER TABLE review_report ADD CONSTRAINT review_report_reason_check
    CHECK (reason IN ('SPAM', 'ABUSE', 'FAKE', 'PERSONAL_INFO', 'OTHER', 'NOT_OWN_PHOTO'));

-- hold_until is set only while a report hold is running; the hold ends by decision or by expiry.
ALTER TABLE review ADD COLUMN hold_until TIMESTAMPTZ;
ALTER TABLE review ADD CONSTRAINT review_hold_requires_hidden
    CHECK (hold_until IS NULL OR status = 'HIDDEN');
CREATE INDEX review_hold_expiry ON review (hold_until) WHERE hold_until IS NOT NULL;

CREATE TABLE review_appeal (
    id         BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    public_id  UUID        NOT NULL DEFAULT gen_random_uuid() UNIQUE,
    review_id  BIGINT      NOT NULL UNIQUE REFERENCES review(id) ON DELETE CASCADE,
    author_id  BIGINT      NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    body       TEXT        NOT NULL CHECK (char_length(body) BETWEEN 1 AND 1000),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now()
);
