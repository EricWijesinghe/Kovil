-- Issue time anchors the 3-hour unpaid reminder; reminded_at keeps it to one notice per account.
ALTER TABLE payment_intent
    ADD COLUMN va_issued_at   TIMESTAMPTZ,
    ADD COLUMN va_reminded_at TIMESTAMPTZ;

CREATE INDEX payment_intent_va_waiting_idx ON payment_intent (state) WHERE state = 'WAITING_FOR_DEPOSIT';
