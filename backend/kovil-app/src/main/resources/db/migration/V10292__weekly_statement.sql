-- A-19: weekly settlement statement, persisted once per Monday-to-Monday week (Asia/Seoul).
-- statement_krw = payment - sales commission - payment commission + coupon and point coverage.
CREATE TABLE weekly_statement (
    week_start              DATE        PRIMARY KEY,
    week_end                DATE        NOT NULL,
    payment_krw             BIGINT      NOT NULL,
    refund_krw              BIGINT      NOT NULL,
    commission_krw          BIGINT      NOT NULL,
    sales_commission_krw    BIGINT      NOT NULL,
    payment_commission_krw  BIGINT      NOT NULL CHECK (payment_commission_krw >= 0),
    coupon_point_krw        BIGINT      NOT NULL CHECK (coupon_point_krw >= 0),
    statement_krw           BIGINT      NOT NULL,
    seller_payable_krw      BIGINT      NOT NULL,
    payout_krw              BIGINT      NOT NULL,
    net_payable_krw         BIGINT      NOT NULL,
    payout_batch_id         UUID,
    created_by              BIGINT      REFERENCES users(id),
    created_at              TIMESTAMPTZ NOT NULL DEFAULT now(),
    CHECK (week_end = week_start + 7)
);

INSERT INTO permission (code, description) VALUES
    ('finance:settlement:write', 'Finance: create and persist the weekly settlement statement and propose its payout batch')
ON CONFLICT (code) DO NOTHING;

INSERT INTO role_permission (role, permission) VALUES
    ('ADMIN', 'finance:settlement:write')
ON CONFLICT DO NOTHING;
