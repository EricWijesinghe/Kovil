-- Seller terms consent after approval (prototype s-approved). One row per user per terms version.
CREATE TABLE seller_terms_consent (
    id            BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    user_id       BIGINT       NOT NULL REFERENCES users (id),
    terms_version TEXT         NOT NULL,
    -- Optional item: seller education and promotion messages. Required items are implied by the row.
    marketing_opt_in BOOLEAN   NOT NULL DEFAULT false,
    accepted_at   TIMESTAMPTZ  NOT NULL DEFAULT now(),
    UNIQUE (user_id, terms_version)
);
