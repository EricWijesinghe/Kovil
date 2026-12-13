-- C-14: a member's Skip on the style quiz, so Home and My keep the quiz band until completion.
CREATE TABLE style_survey_skip (
    user_id    BIGINT      PRIMARY KEY REFERENCES users(id),
    skipped_at TIMESTAMPTZ NOT NULL DEFAULT now()
);

-- C-12 / prototype c-quiz-3: pants waist in the member's size system and optional height.
ALTER TABLE style_survey
    ADD COLUMN waist     TEXT     CHECK (waist IS NULL OR length(waist) BETWEEN 1 AND 12),
    ADD COLUMN height_cm SMALLINT CHECK (height_cm IS NULL OR height_cm BETWEEN 100 AND 250);
