-- C-64/C-65/C-66: question topic chips, author locale for auto-translation, report reason codes.
-- Nullable: existing rows keep no topic and no locale, so they are shown untranslated.
SET lock_timeout = '3s';

ALTER TABLE community_post
    ADD COLUMN topic         TEXT CHECK (topic IN ('SIZE', 'STYLING', 'SKIN_TYPE', 'OTHER')),
    ADD COLUMN author_locale TEXT CHECK (author_locale ~ '^[a-z]{2}$');

ALTER TABLE community_comment
    ADD COLUMN author_locale TEXT CHECK (author_locale ~ '^[a-z]{2}$');

CREATE INDEX community_post_question_topic ON community_post (topic, id DESC)
    WHERE status = 'VISIBLE' AND kind = 'QUESTION';
