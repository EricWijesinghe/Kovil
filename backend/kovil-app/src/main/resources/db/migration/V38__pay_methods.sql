-- V38 payment methods (F06-04): virtual account (VBANK) waits for a deposit before approval,
-- easy pay records its provider. Depends on V12 (payment_intent, payment).
SET lock_timeout = '3s';

ALTER TABLE payment_intent DROP CONSTRAINT payment_intent_state_check;
ALTER TABLE payment_intent ADD CONSTRAINT payment_intent_state_check
    CHECK (state IN ('CREATED','CONFIRMING','WAITING_FOR_DEPOSIT','CONFIRMED','FAILED','EXPIRED'));

ALTER TABLE payment_intent
    ADD COLUMN va_bank_code      TEXT,
    ADD COLUMN va_account_number TEXT,
    ADD COLUMN va_due_at         TIMESTAMPTZ,
    ADD CONSTRAINT payment_intent_va_complete CHECK (
        state <> 'WAITING_FOR_DEPOSIT' OR (va_account_number IS NOT NULL AND va_due_at IS NOT NULL));

CREATE INDEX payment_intent_va_due ON payment_intent (va_due_at) WHERE state = 'WAITING_FOR_DEPOSIT';

ALTER TABLE payment ADD COLUMN easy_pay_provider TEXT;
