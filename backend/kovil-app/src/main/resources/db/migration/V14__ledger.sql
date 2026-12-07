-- V14: double-entry ledger, fee policy, seller settlement lines (ADR-031/032, arch 9.4, 11.7.2).
-- Forward-only. Signed KRW bigint: positive = debit, negative = credit. Journals are append-only
-- and must sum to zero; enforced by deferred constraint triggers at commit.
SET lock_timeout = '3s';

CREATE TABLE ledger_account (
    code        TEXT PRIMARY KEY,
    normal_side TEXT NOT NULL CHECK (normal_side IN ('DR','CR')),
    CONSTRAINT ledger_account_code_fmt CHECK (
        code IN ('buyer_receivable','pg_clearing','platform_fee_revenue','refund_payable','payout_clearing')
        OR code ~ '^seller_payable:[0-9]+$')
);

INSERT INTO ledger_account (code, normal_side) VALUES
    ('buyer_receivable',     'CR'),
    ('pg_clearing',          'DR'),
    ('platform_fee_revenue', 'CR'),
    ('refund_payable',       'CR'),
    ('payout_clearing',      'DR');

CREATE TABLE ledger_journal (
    id          UUID        PRIMARY KEY,                       -- UUIDv7 set by the app
    event_type  TEXT        NOT NULL CHECK (event_type IN (
                    'payment_confirmed','order_confirmed','refund_issued',
                    'refund_reversal','payout_requested','payout_reversed')),
    source_id   UUID        NOT NULL,
    posted_at   TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT ledger_journal_source_uq UNIQUE (event_type, source_id)   -- idempotent posting
);

CREATE TABLE ledger_entry (
    id           UUID        PRIMARY KEY,
    journal_id   UUID        NOT NULL REFERENCES ledger_journal(id),
    account_code TEXT        NOT NULL REFERENCES ledger_account(code),
    amount_krw   BIGINT      NOT NULL CHECK (amount_krw <> 0),
    posted_at    TIMESTAMPTZ NOT NULL DEFAULT now()
);
CREATE INDEX ledger_entry_journal_idx ON ledger_entry (journal_id);
CREATE INDEX ledger_entry_account_idx ON ledger_entry (account_code, posted_at);

-- Append-only: no UPDATE or DELETE on either table.
CREATE FUNCTION ledger_reject_mutation() RETURNS trigger LANGUAGE plpgsql AS $$
BEGIN
    RAISE EXCEPTION 'ledger is append-only (%)', TG_TABLE_NAME USING ERRCODE = 'insufficient_privilege';
END $$;

CREATE TRIGGER ledger_journal_no_mutation BEFORE UPDATE OR DELETE ON ledger_journal
    FOR EACH ROW EXECUTE FUNCTION ledger_reject_mutation();
CREATE TRIGGER ledger_entry_no_mutation BEFORE UPDATE OR DELETE ON ledger_entry
    FOR EACH ROW EXECUTE FUNCTION ledger_reject_mutation();

-- Zero-sum check, deferred to commit so all entries of a journal are visible.
CREATE FUNCTION ledger_check_journal(p_journal UUID) RETURNS void LANGUAGE plpgsql AS $$
DECLARE
    v_count BIGINT;
    v_sum   BIGINT;
BEGIN
    SELECT COUNT(*), COALESCE(SUM(amount_krw), 0) INTO v_count, v_sum
      FROM ledger_entry WHERE journal_id = p_journal;
    IF v_count < 2 OR v_sum <> 0 THEN
        RAISE EXCEPTION 'ledger journal % is unbalanced (entries=%, sum=%)', p_journal, v_count, v_sum
            USING ERRCODE = 'check_violation';
    END IF;
    RETURN;
END $$;

CREATE FUNCTION ledger_journal_entries_check() RETURNS trigger LANGUAGE plpgsql AS $$
BEGIN
    PERFORM ledger_check_journal(NEW.id);
    RETURN NULL;
END $$;

CREATE FUNCTION ledger_entry_journal_check() RETURNS trigger LANGUAGE plpgsql AS $$
BEGIN
    PERFORM ledger_check_journal(NEW.journal_id);
    RETURN NULL;
END $$;

CREATE CONSTRAINT TRIGGER ledger_journal_balanced AFTER INSERT ON ledger_journal
    DEFERRABLE INITIALLY DEFERRED FOR EACH ROW EXECUTE FUNCTION ledger_journal_entries_check();
CREATE CONSTRAINT TRIGGER ledger_entry_balanced AFTER INSERT ON ledger_entry
    DEFERRABLE INITIALLY DEFERRED FOR EACH ROW EXECUTE FUNCTION ledger_entry_journal_check();

-- Take rate per category (NULL category = default). Rows are immutable once effective.
CREATE TABLE fee_policy (
    id                 UUID        PRIMARY KEY,
    version            INT         NOT NULL CHECK (version >= 1),
    category_id        BIGINT      REFERENCES categories(id),
    rate_bp            INT         NOT NULL CHECK (rate_bp BETWEEN 0 AND 3000),
    pg_pass_through_bp INT         NOT NULL CHECK (pg_pass_through_bp BETWEEN 0 AND 1000),
    effective_from     TIMESTAMPTZ NOT NULL,
    CONSTRAINT fee_policy_version_uq UNIQUE NULLS NOT DISTINCT (category_id, version)
);

CREATE FUNCTION fee_policy_immutable() RETURNS trigger LANGUAGE plpgsql AS $$
BEGIN
    IF OLD.effective_from <= now() THEN
        RAISE EXCEPTION 'fee_policy % is effective and immutable', OLD.id USING ERRCODE = 'insufficient_privilege';
    END IF;
    IF TG_OP = 'DELETE' THEN
        RETURN OLD;
    END IF;
    RETURN NEW;
END $$;

CREATE TRIGGER fee_policy_no_mutation BEFORE UPDATE OR DELETE ON fee_policy
    FOR EACH ROW EXECUTE FUNCTION fee_policy_immutable();

-- Assumption: all-in 5.5 % (commission 4.00 % + PG pass-through 1.50 %), inside ADR-032 target of 5-6 %.
INSERT INTO fee_policy (id, version, category_id, rate_bp, pg_pass_through_bp, effective_from)
VALUES ('0196a000-0000-7000-8000-000000000001', 1, NULL, 400, 150, '2026-01-01T00:00:00+09');

-- One row per P3 seller_orders line once the payment is confirmed; released when payable.
CREATE TABLE seller_settlement (
    seller_order_id UUID        PRIMARY KEY,
    order_id        UUID        NOT NULL,
    seller_id       BIGINT      NOT NULL REFERENCES users(id),
    fee_policy_id   UUID        NOT NULL REFERENCES fee_policy(id),
    gross_krw       BIGINT      NOT NULL CHECK (gross_krw >= 0),
    commission_krw  BIGINT      NOT NULL CHECK (commission_krw >= 0),
    pg_fee_krw      BIGINT      NOT NULL CHECK (pg_fee_krw >= 0),
    payable_krw     BIGINT      NOT NULL CHECK (payable_krw >= 0),
    status          TEXT        NOT NULL DEFAULT 'PENDING' CHECK (status IN ('PENDING','RELEASED','REVERSED')),
    release_at      TIMESTAMPTZ,
    released_at     TIMESTAMPTZ,
    created_at      TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT seller_settlement_split CHECK (payable_krw = gross_krw - commission_krw - pg_fee_krw)
);
CREATE INDEX seller_settlement_due_idx ON seller_settlement (release_at) WHERE status = 'PENDING';
CREATE INDEX seller_settlement_seller_idx ON seller_settlement (seller_id, status);
