-- A-16: discretionary (forced) refund on a help-request claim. CS requests; a different finance user
-- approves and the refund runs through the ledger-backed partial refund. Maker-checker is enforced
-- here as well as in the service.
SET lock_timeout = '3s';

CREATE TABLE forced_refund_request (
    id              UUID        PRIMARY KEY,
    return_id       UUID        NOT NULL REFERENCES return_request(id),
    order_id        UUID        NOT NULL REFERENCES orders(id),
    amount_krw      BIGINT      NOT NULL CHECK (amount_krw > 0),
    reason          TEXT        NOT NULL,
    status          TEXT        NOT NULL DEFAULT 'PENDING' CHECK (status IN ('PENDING', 'APPROVED', 'REJECTED')),
    requested_by    BIGINT      NOT NULL REFERENCES users(id),
    requested_at    TIMESTAMPTZ NOT NULL DEFAULT now(),
    decided_by      BIGINT      REFERENCES users(id),
    decided_at      TIMESTAMPTZ,
    decision_reason TEXT,
    CHECK (status = 'PENDING' OR decided_at IS NOT NULL),
    CHECK (decided_by IS NULL OR decided_by <> requested_by)
);
CREATE UNIQUE INDEX forced_refund_one_pending ON forced_refund_request (return_id) WHERE status = 'PENDING';
CREATE INDEX forced_refund_pending_queue ON forced_refund_request (requested_at) WHERE status = 'PENDING';

INSERT INTO permission (code, description) VALUES
    ('admin:claim:mediate',    'CS: request a discretionary refund on a help-request claim'),
    ('finance:refund:approve', 'Finance: approve or reject a discretionary refund request (step-up 2FA)')
ON CONFLICT (code) DO NOTHING;

INSERT INTO role_permission (role, permission) VALUES
    ('ADMIN', 'admin:claim:mediate'),
    ('ADMIN', 'finance:refund:approve')
ON CONFLICT (role, permission) DO NOTHING;
