-- V9825: single-use email links. VERIFY_EMAIL confirms the address after sign-up (a used row means
-- verified); RESET_PASSWORD sets a new password. Only the SHA-256 of the token is stored.
CREATE TABLE auth_email_link (
    id          BIGINT      GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    user_id     BIGINT      NOT NULL REFERENCES users(id),
    purpose     TEXT        NOT NULL CHECK (purpose IN ('VERIFY_EMAIL', 'RESET_PASSWORD')),
    token_hash  TEXT        NOT NULL UNIQUE CHECK (token_hash ~ '^[0-9a-f]{64}$'),
    expires_at  TIMESTAMPTZ NOT NULL,
    used_at     TIMESTAMPTZ,
    created_at  TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE INDEX auth_email_link_user_purpose_idx ON auth_email_link (user_id, purpose);
