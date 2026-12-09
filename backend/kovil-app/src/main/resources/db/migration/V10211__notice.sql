-- A-23: consumer and seller notices. Korean is canonical; consumer notices also carry an English
-- translation made at publish time (other locales fall back to English, then Korean).
SET lock_timeout = '3s';

CREATE TABLE notice (
    id           BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    public_id    UUID        NOT NULL UNIQUE DEFAULT gen_random_uuid(),
    audience     TEXT        NOT NULL CHECK (audience IN ('CONSUMER', 'SELLER')),
    title_ko     TEXT        NOT NULL CHECK (char_length(title_ko) BETWEEN 1 AND 200),
    body_ko      TEXT        NOT NULL CHECK (char_length(body_ko) BETWEEN 1 AND 5000),
    title_en     TEXT        CHECK (char_length(title_en) BETWEEN 1 AND 200),
    body_en      TEXT        CHECK (char_length(body_en) BETWEEN 1 AND 5000),
    created_by   BIGINT      NOT NULL REFERENCES users(id),
    published_at TIMESTAMPTZ NOT NULL DEFAULT now()
);
CREATE INDEX notice_audience_published ON notice (audience, published_at DESC, id DESC);
