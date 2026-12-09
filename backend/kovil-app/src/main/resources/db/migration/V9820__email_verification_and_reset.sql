-- C-09 email verification and C-11 password reset. Existing accounts predate the gate, so they count
-- as verified. New email sign-ups stay unverified until the link in the verification mail is used.
SET lock_timeout = '3s';

ALTER TABLE users ADD COLUMN email_verified_at TIMESTAMPTZ;
UPDATE users SET email_verified_at = now() WHERE email_verified_at IS NULL;

-- Single-use links. Only the SHA-256 of the token is stored; raw tokens exist only in the mail.
CREATE TABLE auth_email_tokens (
    id          BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    user_id     BIGINT      NOT NULL REFERENCES users(id),
    purpose     TEXT        NOT NULL CHECK (purpose IN ('EMAIL_VERIFY', 'PASSWORD_RESET')),
    token_hash  TEXT        NOT NULL UNIQUE,
    expires_at  TIMESTAMPTZ NOT NULL,
    consumed_at TIMESTAMPTZ,
    created_at  TIMESTAMPTZ NOT NULL DEFAULT now()
);
CREATE INDEX auth_email_tokens_live ON auth_email_tokens (user_id, purpose) WHERE consumed_at IS NULL;
