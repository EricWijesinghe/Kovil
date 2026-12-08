-- ADM-14 / 2-10: virtual-account exception queue (overpayment, amount mismatch, refund-account
-- error) and finance permissions. Forward-only.
SET lock_timeout = '3s';

CREATE TABLE payment_exception (
    id               UUID        PRIMARY KEY,
    kind             TEXT        NOT NULL
                     CHECK (kind IN ('OVERPAYMENT', 'AMOUNT_MISMATCH', 'REFUND_ACCOUNT_ERROR')),
    order_id         UUID        NOT NULL REFERENCES orders(id),
    payment_id       UUID        REFERENCES payment(id),
    amount_krw       BIGINT      NOT NULL CHECK (amount_krw > 0),
    status           TEXT        NOT NULL DEFAULT 'OPEN' CHECK (status IN ('OPEN', 'REFUNDED')),
    detail           TEXT,
    resolved_reason  TEXT,
    resolved_by      BIGINT      REFERENCES users(id),
    resolved_at      TIMESTAMPTZ,
    created_at       TIMESTAMPTZ NOT NULL DEFAULT now(),
    CHECK (status = 'OPEN' OR (resolved_reason IS NOT NULL AND resolved_at IS NOT NULL))
);
CREATE INDEX payment_exception_open ON payment_exception (created_at) WHERE status = 'OPEN';

INSERT INTO permission (code, description) VALUES
    ('finance:payment:read',   'Finance: virtual-account deposits and the payment exception queue'),
    ('finance:payment:refund', 'Finance: refund a payment exception (step-up 2FA, reason, audited)')
ON CONFLICT (code) DO NOTHING;

INSERT INTO role_permission (role, permission) VALUES
    ('ADMIN', 'finance:payment:read'),
    ('ADMIN', 'finance:payment:refund')
ON CONFLICT DO NOTHING;
