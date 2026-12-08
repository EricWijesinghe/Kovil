-- V3000 checkout payment method settings (P2-01): enabled flag and PG fee policy per method,
-- and each buyer's last-used method. PayPal stays disabled until P2-03 ships.
-- Depends on V1 (users), V14 (fee_policy).
SET lock_timeout = '3s';

CREATE TABLE payment_method_setting (
    method        TEXT    PRIMARY KEY CHECK (method IN (
                      'KOREAN_CARD', 'OVERSEAS_CARD', 'BANK_TRANSFER',
                      'KAKAO_PAY', 'NAVER_PAY', 'TOSS_PAY', 'PAYPAL')),
    enabled       BOOLEAN NOT NULL DEFAULT TRUE,
    fee_policy_id UUID    REFERENCES fee_policy (id),
    sort_order    INT     NOT NULL UNIQUE
);

INSERT INTO payment_method_setting (method, enabled, sort_order) VALUES
    ('KOREAN_CARD',    TRUE,  1),
    ('OVERSEAS_CARD',  TRUE,  2),
    ('BANK_TRANSFER',  TRUE,  3),
    ('KAKAO_PAY',      TRUE,  4),
    ('NAVER_PAY',      TRUE,  5),
    ('TOSS_PAY',       TRUE,  6),
    ('PAYPAL',         FALSE, 7);

CREATE TABLE buyer_payment_method_pref (
    buyer_id   BIGINT      PRIMARY KEY REFERENCES users (id),
    method     TEXT        NOT NULL REFERENCES payment_method_setting (method),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now()
);
