-- V50: time deals / flash sales. Staff-curated slots with a deal price per SKU, a stock cap and a
-- per-user limit. reserved_qty + sold_qty <= stock_cap is enforced by the DB; reservations take the
-- item row lock (UPDATE ... WHERE cap check), so concurrent checkouts can never oversell.
SET lock_timeout = '3s';

INSERT INTO permission (code, description) VALUES
    ('deal:manage', 'Create, schedule and cancel time deals and their SKU items'),
    ('deal:read',   'Browse active and upcoming time deals')
ON CONFLICT (code) DO NOTHING;

INSERT INTO role_permission (role, permission) VALUES
    ('DEVELOPER', 'deal:manage'), ('DEVELOPER', 'deal:read'),
    ('ADMIN',     'deal:manage'), ('ADMIN',     'deal:read'),
    ('STAFF',     'deal:manage'), ('STAFF',     'deal:read'),
    ('CUSTOMER',  'deal:read')
ON CONFLICT (role, permission) DO NOTHING;

CREATE TABLE time_deal (
    id          BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    public_id   UUID        NOT NULL UNIQUE,
    title       TEXT        NOT NULL CHECK (length(title) BETWEEN 1 AND 120),
    starts_at   TIMESTAMPTZ NOT NULL,
    ends_at     TIMESTAMPTZ NOT NULL,
    status      TEXT        NOT NULL DEFAULT 'SCHEDULED' CHECK (status IN ('SCHEDULED','CANCELLED')),
    created_by  BIGINT      NOT NULL REFERENCES users(id),
    created_at  TIMESTAMPTZ NOT NULL DEFAULT now(),
    CHECK (ends_at > starts_at)
);
CREATE INDEX time_deal_window ON time_deal (status, ends_at);

CREATE TABLE time_deal_item (
    id              BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    deal_id         BIGINT NOT NULL REFERENCES time_deal(id) ON DELETE CASCADE,
    sku_id          BIGINT NOT NULL REFERENCES product_variant(id),
    deal_price_krw  BIGINT NOT NULL CHECK (deal_price_krw > 0),
    stock_cap       INT    NOT NULL CHECK (stock_cap > 0),
    per_user_limit  INT    NOT NULL CHECK (per_user_limit > 0),
    reserved_qty    INT    NOT NULL DEFAULT 0 CHECK (reserved_qty >= 0),
    sold_qty        INT    NOT NULL DEFAULT 0 CHECK (sold_qty >= 0),
    CHECK (reserved_qty + sold_qty <= stock_cap),
    UNIQUE (deal_id, sku_id)
);
CREATE INDEX time_deal_item_sku ON time_deal_item (sku_id);

-- One row per order and item. RESERVED holds quota until confirm (SOLD) or release (RELEASED).
CREATE TABLE time_deal_purchase (
    id          BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    item_id     BIGINT      NOT NULL REFERENCES time_deal_item(id) ON DELETE CASCADE,
    order_id    UUID        NOT NULL,
    buyer_id    BIGINT      NOT NULL REFERENCES users(id),
    qty         INT         NOT NULL CHECK (qty > 0),
    status      TEXT        NOT NULL CHECK (status IN ('RESERVED','SOLD','RELEASED')),
    created_at  TIMESTAMPTZ NOT NULL DEFAULT now(),
    UNIQUE (item_id, order_id)
);
CREATE INDEX time_deal_purchase_order ON time_deal_purchase (order_id);
CREATE INDEX time_deal_purchase_buyer ON time_deal_purchase (item_id, buyer_id);
