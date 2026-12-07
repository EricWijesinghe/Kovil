-- V71: USIM/eSIM partner listings (F15-05, ADR-033 legal gate, ADR-036 CPA cap).
-- No KOVIL stock: every listing is fulfilled by a partner (product type PARTNER_FULFILLED).
-- Listings stay inactive and partners disabled until the owner legal memo clears resale (docs/07-growth.md).
SET lock_timeout = '3s';

CREATE TABLE telecom_partner (
    id                UUID        PRIMARY KEY,
    code              TEXT        NOT NULL UNIQUE CHECK (code ~ '^[A-Z0-9_]{3,32}$'),
    name              TEXT        NOT NULL CHECK (char_length(name) BETWEEN 1 AND 120),
    enabled           BOOLEAN     NOT NULL DEFAULT false,
    handoff_url       TEXT        CHECK (handoff_url IS NULL OR handoff_url ~ '^https://'),
    webhook_secret_enc BYTEA,
    created_at        TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at        TIMESTAMPTZ NOT NULL DEFAULT now(),
    CHECK (NOT enabled OR (handoff_url IS NOT NULL AND webhook_secret_enc IS NOT NULL))
);

CREATE TABLE telecom_listing (
    id                 UUID        PRIMARY KEY,
    partner_id         UUID        NOT NULL REFERENCES telecom_partner(id),
    sku                TEXT        NOT NULL UNIQUE CHECK (char_length(sku) BETWEEN 3 AND 64),
    product_kind       TEXT        NOT NULL CHECK (product_kind IN ('USIM','ESIM')),
    title              TEXT        NOT NULL CHECK (char_length(title) BETWEEN 1 AND 200),
    data_mb            INT         CHECK (data_mb IS NULL OR data_mb >= 0),
    validity_days      INT         NOT NULL CHECK (validity_days BETWEEN 1 AND 365),
    price_krw          BIGINT      NOT NULL CHECK (price_krw >= 0),
    activation_minutes INT         NOT NULL CHECK (activation_minutes BETWEEN 0 AND 10080),
    allowed_visa_types TEXT[],
    min_stay_days      INT         NOT NULL DEFAULT 0 CHECK (min_stay_days >= 0),
    arc_required       BOOLEAN     NOT NULL DEFAULT false,
    commission_krw     BIGINT      NOT NULL CHECK (commission_krw >= 0),
    cpa_cap_krw        BIGINT      NOT NULL CHECK (cpa_cap_krw > 0),
    active             BOOLEAN     NOT NULL DEFAULT false,
    created_at         TIMESTAMPTZ NOT NULL DEFAULT now(),
    CHECK (commission_krw <= cpa_cap_krw)
);
CREATE INDEX telecom_listing_active ON telecom_listing (active, partner_id);

-- Lead and order handoff to the partner. Partner fulfils; KOVIL tracks status via signed callbacks.
CREATE TABLE telecom_order (
    id             UUID        PRIMARY KEY,
    user_id        BIGINT      NOT NULL REFERENCES users(id),
    listing_id     UUID        NOT NULL REFERENCES telecom_listing(id),
    partner_id     UUID        NOT NULL REFERENCES telecom_partner(id),
    price_krw      BIGINT      NOT NULL CHECK (price_krw >= 0),
    status         TEXT        NOT NULL DEFAULT 'PENDING'
                   CHECK (status IN ('PENDING','HANDED_OFF','ACTIVATED','FAILED','CANCELLED')),
    partner_ref    TEXT        UNIQUE,
    last_error     TEXT        CHECK (last_error IS NULL OR char_length(last_error) <= 500),
    created_at     TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at     TIMESTAMPTZ NOT NULL DEFAULT now()
);
CREATE INDEX telecom_order_user ON telecom_order (user_id, created_at DESC);

-- Inbound callback dedupe: a partner replays the same event id; only the first is applied.
CREATE TABLE telecom_callback (
    partner_id  UUID        NOT NULL REFERENCES telecom_partner(id),
    event_id    TEXT        NOT NULL CHECK (char_length(event_id) BETWEEN 1 AND 128),
    order_id    UUID        NOT NULL REFERENCES telecom_order(id),
    status      TEXT        NOT NULL,
    received_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    PRIMARY KEY (partner_id, event_id)
);

-- Commission ledger for settlement. RECEIVABLE: partner owes KOVIL on activation.
-- PAYABLE: reversal when an activated line is cancelled (KOVIL returns the fee).
CREATE TABLE telecom_commission (
    id          UUID        PRIMARY KEY,
    order_id    UUID        NOT NULL REFERENCES telecom_order(id),
    partner_id  UUID        NOT NULL REFERENCES telecom_partner(id),
    direction   TEXT        NOT NULL CHECK (direction IN ('RECEIVABLE','PAYABLE')),
    amount_krw  BIGINT      NOT NULL CHECK (amount_krw > 0),
    status      TEXT        NOT NULL DEFAULT 'ACCRUED' CHECK (status IN ('ACCRUED','SETTLED')),
    created_at  TIMESTAMPTZ NOT NULL DEFAULT now(),
    UNIQUE (order_id, direction)
);
CREATE INDEX telecom_commission_open ON telecom_commission (partner_id, direction) WHERE status = 'ACCRUED';

-- Placeholder partner: HireVisa SIM. Disabled, no handoff URL, no secret. Owner fills config after legal sign-off.
INSERT INTO telecom_partner (id, code, name, enabled)
VALUES ('0195f000-0000-7000-8000-000000000071', 'HIREVISA', 'HireVisa SIM', false);

INSERT INTO telecom_listing (id, partner_id, sku, product_kind, title, data_mb, validity_days,
                             price_krw, activation_minutes, allowed_visa_types, min_stay_days,
                             arc_required, commission_krw, cpa_cap_krw, active)
VALUES ('0195f000-0000-7000-8000-000000000072', '0195f000-0000-7000-8000-000000000071',
        'HIREVISA-USIM-PLACEHOLDER', 'USIM', 'HireVisa USIM (placeholder)', NULL, 30,
        0, 60, ARRAY['D-2','D-4','E-7','F-2','F-5'], 30, true, 0, 1, false);

INSERT INTO permission (code, description) VALUES
    ('telecom:use',            'Compare telecom listings and place partner orders'),
    ('telecom:partner:read',   'Read telecom partners, listings and commission summary'),
    ('telecom:partner:write',  'Configure telecom partners, handoff and listings')
ON CONFLICT (code) DO NOTHING;

INSERT INTO role_permission (role, permission) VALUES
    ('CUSTOMER',  'telecom:use'),
    ('DEVELOPER', 'telecom:use'),
    ('ADMIN',     'telecom:use'),
    ('ADMIN',     'telecom:partner:read'),
    ('ADMIN',     'telecom:partner:write'),
    ('STAFF',     'telecom:partner:read')
ON CONFLICT (role, permission) DO NOTHING;
