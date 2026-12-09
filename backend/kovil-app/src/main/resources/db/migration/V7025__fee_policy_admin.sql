-- Admin fee-policy screens (A-08/A-09/A-10). Sales commission reuses fee_policy (immutable versions).
INSERT INTO permission (code, description) VALUES
    ('settlement:fee:manage', 'Change sales commission and payment fee rates (ADMIN; increases need 30-day notice)')
ON CONFLICT (code) DO NOTHING;

INSERT INTO role_permission (role, permission) VALUES
    ('ADMIN', 'settlement:fee:manage')
ON CONFLICT DO NOTHING;

-- Payment-method fee (PG charge) per method. Versions are immutable once effective, like fee_policy.
CREATE TABLE payment_method_fee_policy (
    id             UUID        PRIMARY KEY,
    version        INT         NOT NULL CHECK (version >= 1),
    method         TEXT        NOT NULL CHECK (method IN ('OVERSEAS_CARD', 'DOMESTIC_CARD', 'BANK_TRANSFER')),
    rate_bp        INT         NOT NULL CHECK (rate_bp BETWEEN 0 AND 1000),
    effective_from TIMESTAMPTZ NOT NULL,
    CONSTRAINT payment_method_fee_policy_version_uq UNIQUE (method, version)
);

CREATE TRIGGER payment_method_fee_policy_no_mutation BEFORE UPDATE OR DELETE ON payment_method_fee_policy
    FOR EACH ROW EXECUTE FUNCTION fee_policy_immutable();

-- Assumption: opening rates from the design prototype (overseas 3.4 %, domestic 2.2 %, transfer 1.5 %).
INSERT INTO payment_method_fee_policy (id, version, method, rate_bp, effective_from) VALUES
    ('0196a000-0000-7000-8000-000000000101', 1, 'OVERSEAS_CARD', 340, '2026-01-01T00:00:00+09'),
    ('0196a000-0000-7000-8000-000000000102', 1, 'DOMESTIC_CARD', 220, '2026-01-01T00:00:00+09'),
    ('0196a000-0000-7000-8000-000000000103', 1, 'BANK_TRANSFER', 150, '2026-01-01T00:00:00+09');
