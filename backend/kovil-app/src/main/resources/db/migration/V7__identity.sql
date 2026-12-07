-- flyway:executeInTransaction=false
-- Identity expand (ADR-003, ADR-039). Expand only: plaintext users.phone stays until the backfill job
-- encrypts it. CONCURRENTLY indexes must run outside a transaction, so the transactional part is
-- wrapped in explicit BEGIN/COMMIT blocks.
-- Key decision: BIGINT internal keys stay; users.public_id carries the UUIDv7 exposed by the API (see
-- docs/P1-allocation.md section 1, blocker 1).

SET lock_timeout = '3s';

BEGIN;

-- Users: public id, encrypted PII with blind indexes, country, lockout state.
ALTER TABLE users
    ADD COLUMN public_id    UUID,
    ADD COLUMN email_enc    BYTEA,
    ADD COLUMN email_bidx   TEXT,
    ADD COLUMN phone_enc    BYTEA,
    ADD COLUMN phone_bidx   TEXT,
    ADD COLUMN country_code TEXT NOT NULL DEFAULT 'KR' CHECK (country_code ~ '^[A-Z]{2}$'),
    ALTER COLUMN phone DROP NOT NULL;

ALTER TABLE users DROP CONSTRAINT users_phone_key;   -- relaxed: email-only accounts (ADR-009)
ALTER TABLE users DROP CONSTRAINT users_status_check;
ALTER TABLE users ADD CONSTRAINT users_status_check
    CHECK (status IN ('ACTIVE', 'SUSPENDED', 'LOCKED', 'DELETED'));

UPDATE users SET public_id = gen_random_uuid() WHERE public_id IS NULL;   -- app sets UUIDv7 on insert
ALTER TABLE users ALTER COLUMN public_id SET NOT NULL;

-- Multi-role grants. Backfill from the single-role column; users.role is retired in a later release.
CREATE TABLE user_role (
    user_id     BIGINT      NOT NULL REFERENCES users(id),
    role        TEXT        NOT NULL CHECK (role IN ('DEVELOPER', 'ADMIN', 'STAFF', 'SELLER', 'CUSTOMER')),
    granted_by  BIGINT      REFERENCES users(id),
    granted_at  TIMESTAMPTZ NOT NULL DEFAULT now(),
    PRIMARY KEY (user_id, role)
);
INSERT INTO user_role (user_id, role) SELECT id, role FROM users;

-- Credentials per provider: Argon2id hash for PASSWORD, AES-GCM sealed secret for TOTP.
CREATE TABLE identity (
    id              BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    user_id         BIGINT      NOT NULL REFERENCES users(id),
    provider        TEXT        NOT NULL CHECK (provider IN ('PASSWORD', 'TOTP')),
    secret_hash     TEXT,
    secret_enc      BYTEA,
    failed_attempts INT         NOT NULL DEFAULT 0 CHECK (failed_attempts >= 0),
    locked_until    TIMESTAMPTZ,
    last_totp_step  BIGINT,                                  -- replay guard for TOTP
    created_at      TIMESTAMPTZ NOT NULL DEFAULT now(),
    UNIQUE (user_id, provider),
    CHECK ((provider = 'PASSWORD' AND secret_hash IS NOT NULL)
        OR (provider = 'TOTP' AND secret_enc IS NOT NULL))
);

-- Consent records (PIPA/GDPR evidence). users.marketing_consent_at stays as the fast path.
CREATE TABLE consent (
    id           BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    user_id      BIGINT      NOT NULL REFERENCES users(id),
    kind         TEXT        NOT NULL CHECK (kind IN ('TERMS', 'PRIVACY', 'MARKETING')),
    version      TEXT        NOT NULL,
    granted_at   TIMESTAMPTZ NOT NULL DEFAULT now(),
    withdrawn_at TIMESTAMPTZ
);
CREATE INDEX consent_user ON consent (user_id, kind);

-- OTP: phone is replaced by a blind index so no plaintext number is stored. Existing codes used
-- an unkeyed hash and cannot verify under HMAC, so they are dropped (they expire in 5 minutes anyway).
DELETE FROM otp_codes;
ALTER TABLE otp_codes
    DROP COLUMN phone,
    ADD COLUMN target_kind TEXT NOT NULL CHECK (target_kind IN ('EMAIL', 'PHONE')),
    ADD COLUMN target_bidx TEXT NOT NULL,
    ADD COLUMN purpose     TEXT NOT NULL CHECK (purpose IN ('SIGN_IN')),
    ADD CONSTRAINT otp_codes_attempts_range CHECK (attempts BETWEEN 0 AND 5);
CREATE INDEX otp_codes_target ON otp_codes (target_bidx, created_at DESC);

-- Refresh tokens: audience (customer 30 d, staff 8 h), rotation timestamp for reuse detection, device.
ALTER TABLE refresh_tokens
    ADD COLUMN audience  TEXT NOT NULL DEFAULT 'CUSTOMER' CHECK (audience IN ('CUSTOMER', 'STAFF')),
    ADD COLUMN used_at   TIMESTAMPTZ,
    ADD COLUMN device_id TEXT,
    ADD COLUMN ip        TEXT;

-- Login and device history for risk scoring. Written for every attempt, including unknown emails.
CREATE TABLE login_events (
    id          BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    user_id     BIGINT      REFERENCES users(id),
    method      TEXT        NOT NULL CHECK (method IN ('PASSWORD', 'EMAIL_OTP', 'PHONE_OTP', 'TOTP', 'REFRESH')),
    outcome     TEXT        NOT NULL CHECK (outcome IN ('SUCCESS', 'FAILURE', 'LOCKED', 'REUSE_DETECTED')),
    ip          TEXT        NOT NULL,
    device_id   TEXT,
    user_agent  TEXT,
    created_at  TIMESTAMPTZ NOT NULL DEFAULT now()
);
CREATE INDEX login_events_user ON login_events (user_id, created_at DESC);

COMMIT;

-- Indexes on the existing users table: built without locking writes.
CREATE UNIQUE INDEX CONCURRENTLY users_public_id_uq ON users (public_id);
CREATE UNIQUE INDEX CONCURRENTLY users_email_bidx_uq ON users (email_bidx) WHERE email_bidx IS NOT NULL;
CREATE UNIQUE INDEX CONCURRENTLY users_phone_bidx_uq ON users (phone_bidx) WHERE phone_bidx IS NOT NULL;
