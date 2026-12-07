-- V27 step-up grants. Opaque 5 min tokens minted after a TOTP re-check; only the SHA-256 is kept.
SET lock_timeout = '3s';

CREATE TABLE step_up_grant (
    token_hash  BYTEA       PRIMARY KEY,                       -- SHA-256 of the opaque token
    user_id     BIGINT      NOT NULL REFERENCES users(id),
    expires_at  TIMESTAMPTZ NOT NULL,
    created_at  TIMESTAMPTZ NOT NULL DEFAULT now()
);
-- shortcut: expired grants are never purged, add a nightly delete when volume matters.
