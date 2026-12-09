-- A-19: weekly settlement statement per seller, Monday to Monday (Asia/Seoul), for confirmed lines.
-- payable = payment - sales commission - payment commission + coupon/point coverage (acceptance A-19).
SET lock_timeout = '3s';

CREATE TABLE weekly_statement (
    id                     UUID        PRIMARY KEY,
    seller_id              BIGINT      NOT NULL REFERENCES users(id),
    week_start             DATE        NOT NULL,
    week_end               DATE        NOT NULL,
    payment_krw            BIGINT      NOT NULL CHECK (payment_krw >= 0),
    sales_commission_krw   BIGINT      NOT NULL CHECK (sales_commission_krw >= 0),
    payment_commission_krw BIGINT      NOT NULL CHECK (payment_commission_krw >= 0),
    coupon_point_krw       BIGINT      NOT NULL,
    payable_krw            BIGINT      NOT NULL,
    payout_id              UUID        UNIQUE REFERENCES payout(id),
    created_at             TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT weekly_statement_week UNIQUE (seller_id, week_start),
    CONSTRAINT weekly_statement_span CHECK (week_end = week_start + 7),
    CONSTRAINT weekly_statement_formula CHECK (
        payable_krw = payment_krw - sales_commission_krw - payment_commission_krw + coupon_point_krw)
);
