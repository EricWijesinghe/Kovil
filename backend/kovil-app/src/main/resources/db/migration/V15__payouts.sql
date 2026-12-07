-- V15: seller payout accounts, payout batches and two-step payouts (ADR-032, ADR-041, arch 11.7.2).
-- Forward-only. Account number is sealed with the shared FieldCipher; only last 4 digits are clear.
SET lock_timeout = '3s';

CREATE TABLE seller_payout_account (
    user_id       BIGINT      PRIMARY KEY REFERENCES users(id),
    bank_code     TEXT        NOT NULL CHECK (bank_code ~ '^[0-9]{3}$'),
    account_enc   BYTEA       NOT NULL,                 -- FieldCipher envelope
    account_last4 TEXT        NOT NULL CHECK (char_length(account_last4) = 4),
    set_at        TIMESTAMPTZ NOT NULL DEFAULT now(),   -- 24 h new-account hold runs from here
    updated_at    TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE TABLE payout_batch (
    id         UUID        PRIMARY KEY,
    created_by BIGINT      NOT NULL REFERENCES users(id),
    item_count INT         NOT NULL CHECK (item_count BETWEEN 0 AND 100),   -- Toss batch limit
    created_at TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE TABLE payout (
    id           UUID        PRIMARY KEY,
    seller_id    BIGINT      NOT NULL REFERENCES users(id),
    amount_krw   BIGINT      NOT NULL CHECK (amount_krw > 0),
    status       TEXT        NOT NULL CHECK (status IN ('PROPOSED','APPROVED','SENT','FAILED','REJECTED')),
    proposed_by  BIGINT      NOT NULL REFERENCES users(id),
    approved_by  BIGINT      REFERENCES users(id),
    batch_id     UUID        REFERENCES payout_batch(id),
    journal_id   UUID        NOT NULL REFERENCES ledger_journal(id),
    provider_key TEXT        UNIQUE,
    last_error   TEXT,
    proposed_at  TIMESTAMPTZ NOT NULL DEFAULT now(),
    decided_at   TIMESTAMPTZ,
    CONSTRAINT payout_four_eyes CHECK (approved_by IS NULL OR approved_by <> proposed_by)
);
CREATE INDEX payout_seller_month_idx ON payout (seller_id, proposed_at) WHERE status <> 'REJECTED';
CREATE INDEX payout_status_idx ON payout (status, proposed_at);

INSERT INTO permission (code, description) VALUES
    ('seller:balance:read',   'Seller: read own balance and payouts'),
    ('seller:payout:manage',  'Seller: set own payout bank account'),
    ('payout:propose',        'Propose a payout, creating a hold (STAFF, ADMIN)'),
    ('payout:approve',        'Approve or reject a proposed payout (ADMIN; step-up above 5M KRW)'),
    ('settlement:reconcile',  'Read the ledger reconciliation report (ADMIN)')
ON CONFLICT (code) DO NOTHING;

INSERT INTO role_permission (role, permission) VALUES
    ('SELLER', 'seller:balance:read'),
    ('SELLER', 'seller:payout:manage'),
    ('STAFF',  'payout:propose'),
    ('ADMIN',  'payout:propose'),
    ('ADMIN',  'payout:approve'),
    ('ADMIN',  'settlement:reconcile')
ON CONFLICT DO NOTHING;
