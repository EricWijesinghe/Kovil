-- Help-request claim mediation (A-16). CS asks for a discretionary (직권) refund on a rejected
-- return; finance approves it before any money moves. One open request per return.
CREATE TABLE discretionary_refund (
    id             UUID PRIMARY KEY,
    return_id      UUID        NOT NULL REFERENCES return_request (id),
    order_id       UUID        NOT NULL REFERENCES orders (id),
    amount_krw     BIGINT      NOT NULL CHECK (amount_krw > 0),
    reason         VARCHAR(500) NOT NULL,
    status         VARCHAR(16) NOT NULL DEFAULT 'PENDING' CHECK (status IN ('PENDING', 'APPROVED', 'REJECTED')),
    requested_by   BIGINT      NOT NULL,
    requested_at   TIMESTAMPTZ NOT NULL DEFAULT now(),
    decided_by     BIGINT,
    decided_at     TIMESTAMPTZ,
    decision_note  VARCHAR(500)
);

CREATE UNIQUE INDEX discretionary_refund_open_per_return ON discretionary_refund (return_id) WHERE status = 'PENDING';
CREATE INDEX discretionary_refund_status_idx ON discretionary_refund (status, requested_at);

INSERT INTO permission (code, description) VALUES
    ('admin:return:mediate', 'Staff: request a discretionary refund on a help-requested claim'),
    ('finance:discretionary:approve', 'Finance: approve or reject a discretionary refund request')
ON CONFLICT (code) DO NOTHING;
INSERT INTO role_permission (role, permission) VALUES
    ('ADMIN', 'admin:return:mediate'),
    ('STAFF', 'admin:return:mediate'),
    ('DEVELOPER', 'admin:return:mediate'),
    ('FINANCE', 'finance:discretionary:approve'),
    ('ADMIN', 'finance:discretionary:approve')
ON CONFLICT (role, permission) DO NOTHING;
