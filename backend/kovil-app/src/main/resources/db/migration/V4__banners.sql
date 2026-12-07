-- Curved glass ad tiles on the customer home, managed by staff (marketing).
CREATE TABLE banners (
    id         BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    title      TEXT        NOT NULL,
    subtitle   TEXT,
    emoji      TEXT,
    locale     TEXT,                                   -- NULL = every language
    link_type  TEXT        NOT NULL CHECK (link_type IN ('category','search','product','none')),
    link_value TEXT,
    color_from TEXT        NOT NULL DEFAULT '#7C5CFF' CHECK (color_from ~ '^#[0-9A-Fa-f]{6}$'),
    color_to   TEXT        NOT NULL DEFAULT '#3A2BB8' CHECK (color_to ~ '^#[0-9A-Fa-f]{6}$'),
    sort       INT         NOT NULL DEFAULT 0,
    active     BOOLEAN     NOT NULL DEFAULT TRUE,
    starts_at  TIMESTAMPTZ,
    ends_at    TIMESTAMPTZ,
    created_by BIGINT REFERENCES users(id),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now()
);
CREATE INDEX banners_live ON banners (sort) WHERE active;
