-- V63: trust and safety. Reports, IP takedown notices (notice-and-takedown with counter-notice),
-- sanctions with expiry, and appeals. Every decision is also written to audit_log by the service.
-- Internal BIGINT keys stay in SQL; API callers only ever see public_id UUIDs.
SET lock_timeout = '3s';

-- User, product or seller report. Product reports target products; user reports target accounts.
CREATE TABLE trust_report (
    id              UUID        PRIMARY KEY,
    reporter_id     BIGINT      NOT NULL REFERENCES users(id),
    subject_type    TEXT        NOT NULL CHECK (subject_type IN ('PRODUCT','USER')),
    product_id      BIGINT      REFERENCES products(id),
    target_user_id  BIGINT      REFERENCES users(id),
    reason          TEXT        NOT NULL CHECK (reason IN ('COUNTERFEIT','PROHIBITED','FRAUD','HARASSMENT','OTHER')),
    detail          TEXT        CHECK (detail IS NULL OR length(detail) <= 1000),
    status          TEXT        NOT NULL DEFAULT 'OPEN' CHECK (status IN ('OPEN','ACTIONED','DISMISSED')),
    decided_by      BIGINT      REFERENCES users(id),
    decided_at      TIMESTAMPTZ,
    created_at      TIMESTAMPTZ NOT NULL DEFAULT now(),
    CHECK ((subject_type = 'PRODUCT') = (product_id IS NOT NULL)),
    CHECK ((subject_type = 'USER') = (target_user_id IS NOT NULL)),
    CHECK ((status = 'OPEN') = (decided_at IS NULL))
);
CREATE INDEX trust_report_open ON trust_report (created_at) WHERE status = 'OPEN';

-- IP-rights-holder takedown notice. Public intake; good-faith attestation is mandatory.
CREATE TABLE trust_takedown (
    id                  UUID        PRIMARY KEY,
    claimant_name       TEXT        NOT NULL CHECK (length(claimant_name) BETWEEN 1 AND 100),
    claimant_email      TEXT        NOT NULL CHECK (position('@' IN claimant_email) > 1 AND length(claimant_email) <= 254),
    rights_basis        TEXT        NOT NULL CHECK (rights_basis IN ('COPYRIGHT','TRADEMARK')),
    work_ref            TEXT        NOT NULL CHECK (length(work_ref) BETWEEN 1 AND 500),
    product_id          BIGINT      NOT NULL REFERENCES products(id),
    good_faith_attested BOOLEAN     NOT NULL CHECK (good_faith_attested),
    status              TEXT        NOT NULL DEFAULT 'RECEIVED'
                        CHECK (status IN ('RECEIVED','REMOVED','COUNTER_NOTICED','RESTORED','REJECTED')),
    removed_at          TIMESTAMPTZ,
    restore_after       TIMESTAMPTZ,
    decided_by          BIGINT      REFERENCES users(id),
    created_at          TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at          TIMESTAMPTZ NOT NULL DEFAULT now(),
    CHECK ((status IN ('REMOVED','COUNTER_NOTICED','RESTORED')) = (removed_at IS NOT NULL))
);
CREATE INDEX trust_takedown_status ON trust_takedown (status, created_at);

-- Seller counter-notice. Restoring the listing waits for the statutory window (restore_after).
CREATE TABLE trust_counter_notice (
    takedown_id          UUID        PRIMARY KEY REFERENCES trust_takedown(id),
    uploader_id          BIGINT      NOT NULL REFERENCES users(id),
    statement            TEXT        NOT NULL CHECK (length(statement) BETWEEN 1 AND 2000),
    consent_jurisdiction BOOLEAN     NOT NULL CHECK (consent_jurisdiction),
    created_at           TIMESTAMPTZ NOT NULL DEFAULT now()
);

-- A sanction on a product (listing) or on an account. Expiry is checked at read time.
CREATE TABLE trust_sanction (
    id              UUID        PRIMARY KEY,
    subject_type    TEXT        NOT NULL CHECK (subject_type IN ('USER','PRODUCT')),
    subject_user_id BIGINT      NOT NULL REFERENCES users(id),
    product_id      BIGINT      REFERENCES products(id),
    kind            TEXT        NOT NULL CHECK (kind IN ('WARN','LISTING_REMOVAL','SELLING_SUSPENSION','ACCOUNT_SUSPENSION')),
    reason          TEXT        NOT NULL CHECK (length(reason) BETWEEN 1 AND 500),
    report_id       UUID        REFERENCES trust_report(id),
    takedown_id     UUID        REFERENCES trust_takedown(id),
    status          TEXT        NOT NULL DEFAULT 'ACTIVE' CHECK (status IN ('ACTIVE','LIFTED')),
    starts_at       TIMESTAMPTZ NOT NULL DEFAULT now(),
    expires_at      TIMESTAMPTZ,
    created_by      BIGINT      NOT NULL REFERENCES users(id),
    created_at      TIMESTAMPTZ NOT NULL DEFAULT now(),
    lifted_by       BIGINT      REFERENCES users(id),
    lifted_at       TIMESTAMPTZ,
    CHECK ((subject_type = 'PRODUCT') = (product_id IS NOT NULL)),
    CHECK ((subject_type = 'PRODUCT' AND kind IN ('WARN','LISTING_REMOVAL'))
        OR (subject_type = 'USER' AND kind IN ('WARN','SELLING_SUSPENSION','ACCOUNT_SUSPENSION'))),
    CHECK (expires_at IS NULL OR expires_at > starts_at),
    CHECK ((status = 'LIFTED') = (lifted_at IS NOT NULL))
);
CREATE INDEX trust_sanction_user_active ON trust_sanction (subject_user_id) WHERE status = 'ACTIVE';
CREATE INDEX trust_sanction_product_active ON trust_sanction (product_id) WHERE status = 'ACTIVE';
CREATE INDEX trust_sanction_takedown ON trust_sanction (takedown_id) WHERE takedown_id IS NOT NULL;

-- Appeal against one sanction. At most one per sanction.
CREATE TABLE trust_appeal (
    id           UUID        PRIMARY KEY,
    sanction_id  UUID        NOT NULL UNIQUE REFERENCES trust_sanction(id),
    appellant_id BIGINT      NOT NULL REFERENCES users(id),
    body         TEXT        NOT NULL CHECK (length(body) BETWEEN 1 AND 2000),
    status       TEXT        NOT NULL DEFAULT 'PENDING' CHECK (status IN ('PENDING','UPHELD','OVERTURNED')),
    decided_by   BIGINT      REFERENCES users(id),
    decided_at   TIMESTAMPTZ,
    created_at   TIMESTAMPTZ NOT NULL DEFAULT now(),
    CHECK ((status = 'PENDING') = (decided_at IS NULL))
);

INSERT INTO permission (code, description) VALUES
    ('trust:report:write',  'Report a product or account'),
    ('trust:appeal:write',  'Appeal a sanction on own product or account'),
    ('trust:counter:write', 'File a counter-notice against a takedown of own product'),
    ('trust:review:read',   'Read the trust and safety queues'),
    ('trust:sanction:write', 'Decide reports, takedowns and appeals; issue and lift sanctions');

INSERT INTO role_permission (role, permission) VALUES
    ('CUSTOMER', 'trust:report:write'),
    ('SELLER',   'trust:report:write'),
    ('CUSTOMER', 'trust:appeal:write'),
    ('SELLER',   'trust:appeal:write'),
    ('SELLER',   'trust:counter:write'),
    ('ADMIN',    'trust:review:read'),
    ('STAFF',    'trust:review:read'),
    ('ADMIN',    'trust:sanction:write');
