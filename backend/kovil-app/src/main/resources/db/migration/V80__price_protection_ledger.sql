-- Price protection pays in points (ADR-MRP-1 item 2). The credit is booked as marketing expense against
-- a points liability in the settlement ledger; a claim reversed by a return reverses both legs.
ALTER TABLE ledger_account DROP CONSTRAINT ledger_account_code_fmt;
ALTER TABLE ledger_account ADD CONSTRAINT ledger_account_code_fmt CHECK (
    code IN ('buyer_receivable','pg_clearing','platform_fee_revenue','refund_payable','payout_clearing',
             'marketing_expense','points_liability')
    OR code ~ '^seller_payable:[0-9]+$');
INSERT INTO ledger_account (code, normal_side) VALUES
    ('marketing_expense', 'DR'),
    ('points_liability',  'CR');

ALTER TABLE ledger_journal DROP CONSTRAINT ledger_journal_event_type_check;
ALTER TABLE ledger_journal ADD CONSTRAINT ledger_journal_event_type_check CHECK (event_type IN (
    'payment_confirmed','order_confirmed','refund_issued','refund_reversal','payout_requested','payout_reversed',
    'price_protection_credit','price_protection_reversal'));

ALTER TABLE points_journal DROP CONSTRAINT points_journal_kind_check;
ALTER TABLE points_journal ADD CONSTRAINT points_journal_kind_check CHECK (kind IN
    ('EARN_PURCHASE','EARN_CHECKIN','EARN_REFERRAL','SPEND_CHECKOUT','EXPIRE','REVERSE_EARN','RESTORE_SPEND',
     'EARN_PRICE_PROTECTION'));

ALTER TABLE price_protection_claim ADD COLUMN reversed_at TIMESTAMPTZ;
