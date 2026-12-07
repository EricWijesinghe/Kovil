-- V11: orders, per-seller order groups, order lines (P3, E11). Forward-only.
-- Legacy V2 BIGINT tables are renamed, not dropped; P5 drops them after a zero-row check.
SET lock_timeout = '3s';

ALTER TABLE orders RENAME TO orders_legacy;
ALTER TABLE order_items RENAME TO order_items_legacy;
ALTER TABLE payments RENAME TO payments_legacy;

CREATE SEQUENCE order_no_seq;

-- id is the UUIDv7 that also serves as the Toss orderId.
CREATE TABLE orders (
    id                     UUID        PRIMARY KEY,
    order_no               TEXT        NOT NULL UNIQUE,
    buyer_id               BIGINT      NOT NULL REFERENCES users(id),
    address_id             UUID        NOT NULL,
    status                 TEXT        NOT NULL CHECK (status IN ('PENDING_PAYMENT','PAID','PREPARING','SHIPPED','DELIVERED','PURCHASE_CONFIRMED','CANCELLED','REFUNDED')),
    items_krw              BIGINT      NOT NULL CHECK (items_krw >= 0),
    discount_krw           BIGINT      NOT NULL DEFAULT 0 CHECK (discount_krw >= 0),
    shipping_krw           BIGINT      NOT NULL DEFAULT 0 CHECK (shipping_krw >= 0),
    total_krw              BIGINT      NOT NULL,
    currency               TEXT        NOT NULL DEFAULT 'KRW' CHECK (currency = 'KRW'),
    reservation_expires_at TIMESTAMPTZ NOT NULL,
    cancel_reason          TEXT,
    paid_at                TIMESTAMPTZ,
    cancelled_at           TIMESTAMPTZ,
    created_at             TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at             TIMESTAMPTZ NOT NULL DEFAULT now(),
    version                INT         NOT NULL DEFAULT 0,
    CHECK (total_krw = items_krw - discount_krw + shipping_krw)
);
CREATE INDEX orders_buyer ON orders (buyer_id, created_at DESC);
CREATE INDEX orders_pending_expiry ON orders (reservation_expires_at) WHERE status = 'PENDING_PAYMENT';

CREATE TABLE seller_orders (
    id           UUID        PRIMARY KEY,
    order_id     UUID        NOT NULL REFERENCES orders(id),
    seller_id    BIGINT      NOT NULL REFERENCES users(id),
    status       TEXT        NOT NULL CHECK (status IN ('PENDING_PAYMENT','PAID','PREPARING','SHIPPED','DELIVERED','PURCHASE_CONFIRMED','CANCELLED','REFUNDED')),
    subtotal_krw BIGINT      NOT NULL CHECK (subtotal_krw >= 0),
    fee_krw      BIGINT      NOT NULL DEFAULT 0 CHECK (fee_krw >= 0),
    payable_krw  BIGINT      NOT NULL,
    carrier_code TEXT,
    tracking_no  TEXT,
    shipped_at   TIMESTAMPTZ,
    delivered_at TIMESTAMPTZ,
    confirmed_at TIMESTAMPTZ,
    release_at   TIMESTAMPTZ,
    created_at   TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at   TIMESTAMPTZ NOT NULL DEFAULT now(),
    version      INT         NOT NULL DEFAULT 0,
    UNIQUE (order_id, seller_id),
    CHECK (payable_krw = subtotal_krw - fee_krw)
);
CREATE INDEX seller_orders_seller ON seller_orders (seller_id, created_at DESC);

CREATE TABLE order_lines (
    id              UUID   PRIMARY KEY,
    order_id        UUID   NOT NULL REFERENCES orders(id),
    seller_order_id UUID   NOT NULL REFERENCES seller_orders(id),
    sku_id          BIGINT NOT NULL REFERENCES product_variant(id),
    sku_public_id   UUID   NOT NULL,
    product_title   TEXT   NOT NULL,
    size            TEXT   NOT NULL,
    color           TEXT   NOT NULL,
    qty             INT    NOT NULL CHECK (qty BETWEEN 1 AND 99),
    unit_price_krw  BIGINT NOT NULL CHECK (unit_price_krw > 0),
    line_total_krw  BIGINT NOT NULL,
    CHECK (line_total_krw = unit_price_krw * qty)
);
CREATE INDEX order_lines_order ON order_lines (order_id);

INSERT INTO permission (code, description) VALUES
    ('order:place',       'Checkout, read and cancel own orders'),
    ('order:read',        'Staff: list all orders (buyer as id only)'),
    ('seller:order:read', 'Seller: list own order groups'),
    ('seller:order:write','Seller: mark own order groups preparing or shipped')
ON CONFLICT (code) DO NOTHING;
INSERT INTO role_permission (role, permission) VALUES
    ('CUSTOMER', 'order:place'),
    ('STAFF',    'order:read'),
    ('ADMIN',    'order:read'),
    ('DEVELOPER','order:read'),
    ('SELLER',   'seller:order:read'),
    ('SELLER',   'seller:order:write')
ON CONFLICT (role, permission) DO NOTHING;
