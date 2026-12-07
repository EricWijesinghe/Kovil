-- V34: referral codes, attribution, rewards, welcome pack (F15-01, ADR-041). Forward-only.
SET lock_timeout = '3s';

-- One stable share code per user; generated on first read.
CREATE TABLE referral_codes (
    user_id     BIGINT      PRIMARY KEY REFERENCES users(id),
    code        TEXT        NOT NULL UNIQUE CHECK (char_length(code) = 8),
    created_at  TIMESTAMPTZ NOT NULL DEFAULT now()
);

-- Signup-time facts per account, keyed HMAC (BlindIndex), never raw IP or device id.
CREATE TABLE account_fingerprints (
    user_id      BIGINT      PRIMARY KEY REFERENCES users(id),
    device_hash  TEXT,
    ip_hash      TEXT,
    created_at   TIMESTAMPTZ NOT NULL DEFAULT now()
);
CREATE INDEX account_fingerprints_ip ON account_fingerprints (ip_hash, created_at);

-- One attribution per referee. REWARDED only after the referee's first qualifying 구매확정.
CREATE TABLE referrals (
    id                  BIGINT      GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    public_id           UUID        NOT NULL UNIQUE,
    referrer_user_id    BIGINT      NOT NULL REFERENCES users(id),
    referee_user_id     BIGINT      NOT NULL UNIQUE REFERENCES users(id),
    code                TEXT        NOT NULL,
    status              TEXT        NOT NULL DEFAULT 'ATTRIBUTED'
                        CHECK (status IN ('ATTRIBUTED', 'REWARDED', 'BLOCKED')),
    block_reason        TEXT,
    referrer_points     BIGINT      NOT NULL DEFAULT 0 CHECK (referrer_points >= 0),
    referee_points      BIGINT      NOT NULL DEFAULT 0 CHECK (referee_points >= 0),
    created_at          TIMESTAMPTZ NOT NULL DEFAULT now(),
    rewarded_at         TIMESTAMPTZ,
    CHECK (referrer_user_id <> referee_user_id),
    CHECK ((status = 'BLOCKED') = (block_reason IS NOT NULL))
);
CREATE INDEX referrals_referrer_status ON referrals (referrer_user_id, status, created_at);

-- Welcome bundle, once per account. Coupons are issued by the promo module from the event.
CREATE TABLE welcome_packs (
    user_id     BIGINT      PRIMARY KEY REFERENCES users(id),
    public_id   UUID        NOT NULL UNIQUE,
    bundle_key  TEXT        NOT NULL,
    issued_at   TIMESTAMPTZ NOT NULL DEFAULT now()
);

INSERT INTO permission (code, description) VALUES
    ('referral:use', 'Read own referral code and claim a referral or welcome pack')
ON CONFLICT (code) DO NOTHING;

INSERT INTO role_permission (role, permission) VALUES
    ('CUSTOMER',  'referral:use'),
    ('DEVELOPER', 'referral:use')
ON CONFLICT (role, permission) DO NOTHING;
