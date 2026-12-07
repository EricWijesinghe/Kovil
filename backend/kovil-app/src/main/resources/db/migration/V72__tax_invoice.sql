-- V72: tax invoices (세금계산서), cash receipts (현금영수증), seller commission statements (F08-06).
-- Issuance is asynchronous: rows start PENDING and a retry job drives them to ISSUED or FAILED.
-- Provider management keys are the row UUIDs, so a retry after a timeout cannot double-issue.
-- Blocked on tax adviser sign-off for live use (ADR-033); the adapters are env-gated.
SET lock_timeout = '3s';

CREATE TABLE commission_statement (
    id             UUID        PRIMARY KEY,
    seller_id      BIGINT      NOT NULL REFERENCES users(id),
    period_month   DATE        NOT NULL CHECK (period_month = date_trunc('month', period_month)::date),
    order_count    INT         NOT NULL CHECK (order_count >= 0),
    gross_krw      BIGINT      NOT NULL CHECK (gross_krw >= 0),
    commission_krw BIGINT      NOT NULL CHECK (commission_krw >= 0),
    created_at     TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT commission_statement_month_uq UNIQUE (seller_id, period_month)
);

CREATE TABLE tax_invoice (
    id               UUID        PRIMARY KEY,
    kind             TEXT        NOT NULL CHECK (kind IN ('B2B_BUYER','SELLER_COMMISSION')),
    source_key       TEXT        NOT NULL,              -- order id (B2B_BUYER) or statement id
    party_user_id    BIGINT      NOT NULL REFERENCES users(id),
    counterparty_brn TEXT        NOT NULL CHECK (counterparty_brn ~ '^[0-9]{10}$'),
    counterparty_name TEXT       NOT NULL CHECK (length(counterparty_name) BETWEEN 1 AND 200),
    counterparty_ceo TEXT        CHECK (counterparty_ceo IS NULL OR length(counterparty_ceo) <= 100),
    counterparty_email TEXT      CHECK (counterparty_email IS NULL OR length(counterparty_email) <= 254),
    supply_krw       BIGINT      NOT NULL CHECK (supply_krw >= 0),
    vat_krw          BIGINT      NOT NULL CHECK (vat_krw >= 0),
    total_krw        BIGINT      NOT NULL CHECK (total_krw = supply_krw + vat_krw),
    issue_date       DATE        NOT NULL,
    status           TEXT        NOT NULL DEFAULT 'PENDING' CHECK (status IN ('PENDING','ISSUED','FAILED')),
    attempts         SMALLINT    NOT NULL DEFAULT 0 CHECK (attempts >= 0),
    next_attempt_at  TIMESTAMPTZ NOT NULL DEFAULT now(),
    provider_ref     TEXT,
    last_error       TEXT        CHECK (last_error IS NULL OR length(last_error) <= 500),
    created_at       TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at       TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT tax_invoice_source_uq UNIQUE (kind, source_key),
    CONSTRAINT tax_invoice_issued_ref CHECK (status <> 'ISSUED' OR provider_ref IS NOT NULL)
);
CREATE INDEX tax_invoice_due ON tax_invoice (next_attempt_at) WHERE status = 'PENDING';

-- Cash receipts for virtual-account payments. identity_no is kept for retries, cleared on ISSUED.
CREATE TABLE cash_receipt (
    id              UUID        PRIMARY KEY,
    order_id        UUID        NOT NULL UNIQUE REFERENCES orders(id),
    buyer_id        BIGINT      NOT NULL REFERENCES users(id),
    amount_krw      BIGINT      NOT NULL CHECK (amount_krw > 0),
    purpose         TEXT        NOT NULL CHECK (purpose IN ('INCOME_DEDUCTION','EXPENSE_PROOF')),
    identity_masked TEXT        NOT NULL CHECK (length(identity_masked) BETWEEN 4 AND 30),
    identity_no    BYTEA,  -- FieldCipher envelope; NULL once ISSUED
    status          TEXT        NOT NULL DEFAULT 'PENDING' CHECK (status IN ('PENDING','ISSUED','FAILED')),
    attempts        SMALLINT    NOT NULL DEFAULT 0 CHECK (attempts >= 0),
    next_attempt_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    provider_ref    TEXT,
    receipt_url     TEXT,
    last_error      TEXT        CHECK (last_error IS NULL OR length(last_error) <= 500),
    created_at      TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at      TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT cash_receipt_issued_identity CHECK (status <> 'ISSUED' OR identity_no IS NULL)
);
CREATE INDEX cash_receipt_due ON cash_receipt (next_attempt_at) WHERE status = 'PENDING';

INSERT INTO permission (code, description) VALUES
    ('tax:invoice:read',   'List tax invoices and cash receipts'),
    ('tax:invoice:retry',  'Re-queue failed tax invoices and cash receipts'),
    ('tax:statement:issue', 'Generate monthly seller commission statements');

INSERT INTO role_permission (role, permission) VALUES
    ('ADMIN', 'tax:invoice:read'),
    ('ADMIN', 'tax:invoice:retry'),
    ('ADMIN', 'tax:statement:issue'),
    ('STAFF', 'tax:invoice:read');
