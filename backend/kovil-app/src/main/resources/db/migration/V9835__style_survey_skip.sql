-- C-14: remember that a member skipped the style survey so Home and My can stop showing the survey card.
CREATE TABLE style_survey_skip (
    user_id     BIGINT      PRIMARY KEY REFERENCES users(id),
    skipped_at  TIMESTAMPTZ NOT NULL DEFAULT now()
);
