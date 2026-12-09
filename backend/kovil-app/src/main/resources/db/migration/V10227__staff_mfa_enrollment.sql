-- Staff TOTP enrollment (ADR-010). The secret stays pending until the first valid code, so an
-- abandoned setup never turns TOTP sign-in on. Recovery codes are single use and stored as SHA-256.
CREATE TABLE staff_totp_pending (
    user_id    BIGINT      PRIMARY KEY REFERENCES users(id),
    secret_enc BYTEA       NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE TABLE staff_recovery_code (
    user_id    BIGINT      NOT NULL REFERENCES users(id),
    code_hash  TEXT        NOT NULL CHECK (char_length(code_hash) = 64),
    used_at    TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    PRIMARY KEY (user_id, code_hash)
);
