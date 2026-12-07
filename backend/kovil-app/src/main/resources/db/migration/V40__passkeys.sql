-- V40: WebAuthn passkeys (T01-06). One row per registered credential; the attested credential data
-- is the webauthn4j serialization (AAGUID + credential id + COSE public key). Forward-only.
SET lock_timeout = '3s';

CREATE TABLE passkey_credential (
    id                    BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    user_id               BIGINT      NOT NULL REFERENCES users(id),
    credential_id        BYTEA       NOT NULL UNIQUE,
    attested_credential  BYTEA       NOT NULL,
    sign_count            BIGINT      NOT NULL DEFAULT 0 CHECK (sign_count >= 0),
    created_at            TIMESTAMPTZ NOT NULL DEFAULT now(),
    last_used_at          TIMESTAMPTZ
);
CREATE INDEX passkey_credential_user ON passkey_credential (user_id);

-- Passkey logins are recorded in login_events; widen the closed method list.
ALTER TABLE login_events DROP CONSTRAINT IF EXISTS login_events_method_check;
ALTER TABLE login_events ADD CONSTRAINT login_events_method_check
    CHECK (method IN ('PASSWORD', 'EMAIL_OTP', 'PHONE_OTP', 'TOTP', 'REFRESH', 'PASSKEY'));
