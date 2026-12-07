-- V17: shipment tracking (carrier polling) and purchase-confirmation support. Forward-only.
-- Depends on V11 (seller_orders) and V16 (return_request, read by the auto-confirm guard).
SET lock_timeout = '3s';

CREATE TABLE shipment (
    id              UUID        PRIMARY KEY,
    seller_order_id UUID        NOT NULL REFERENCES seller_orders(id),
    carrier_code    TEXT        NOT NULL CHECK (carrier_code IN
                      ('CJ_LOGISTICS','HANJIN','LOTTE','EPOST','LOGEN')),
    tracking_no     TEXT        NOT NULL CHECK (tracking_no ~ '^[A-Za-z0-9-]{4,40}$'),
    status          TEXT        NOT NULL DEFAULT 'REGISTERED' CHECK (status IN
                      ('REGISTERED','IN_TRANSIT','OUT_FOR_DELIVERY','DELIVERED','EXCEPTION')),
    next_poll_at    TIMESTAMPTZ NOT NULL DEFAULT now(),
    poll_failures   INT         NOT NULL DEFAULT 0 CHECK (poll_failures >= 0),
    delivered_at    TIMESTAMPTZ,
    created_at      TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at      TIMESTAMPTZ NOT NULL DEFAULT now(),
    version         INT         NOT NULL DEFAULT 0,
    UNIQUE (carrier_code, tracking_no),
    CHECK ((status = 'DELIVERED') = (delivered_at IS NOT NULL))
);
CREATE INDEX shipment_due ON shipment (next_poll_at) WHERE status <> 'DELIVERED';
CREATE INDEX shipment_seller_order ON shipment (seller_order_id);

CREATE TABLE shipment_event (
    shipment_id UUID        NOT NULL REFERENCES shipment(id) ON DELETE CASCADE,
    occurred_at TIMESTAMPTZ NOT NULL,
    status      TEXT        NOT NULL,
    PRIMARY KEY (shipment_id, occurred_at, status)
);

INSERT INTO permission (code, description) VALUES
    ('shipment:read', 'Buyer: track shipments of own orders')
ON CONFLICT (code) DO NOTHING;
INSERT INTO role_permission (role, permission) VALUES
    ('CUSTOMER', 'shipment:read')
ON CONFLICT (role, permission) DO NOTHING;
