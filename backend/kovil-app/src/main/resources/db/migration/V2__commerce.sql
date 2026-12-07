-- Commerce: address book, orders (server-priced snapshots), per-seller fulfilment, Toss payments.

CREATE TABLE addresses (
    id          BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    user_id     BIGINT      NOT NULL REFERENCES users(id),
    label       TEXT,
    recipient   TEXT        NOT NULL,
    phone       TEXT        NOT NULL,
    road_addr   TEXT        NOT NULL,
    jibun_addr  TEXT,
    eng_addr    TEXT,
    zip         TEXT        NOT NULL,
    detail      TEXT        NOT NULL DEFAULT '',
    is_default  BOOLEAN     NOT NULL DEFAULT FALSE,
    deleted     BOOLEAN     NOT NULL DEFAULT FALSE,
    created_at  TIMESTAMPTZ NOT NULL DEFAULT now()
);
CREATE INDEX addresses_user ON addresses (user_id) WHERE NOT deleted;
CREATE UNIQUE INDEX addresses_one_default ON addresses (user_id) WHERE is_default AND NOT deleted;

CREATE TABLE orders (
    id               BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    public_id        TEXT        NOT NULL UNIQUE,          -- Toss orderId: [A-Za-z0-9_-]{6,64}
    user_id          BIGINT      NOT NULL REFERENCES users(id),
    status           TEXT        NOT NULL DEFAULT 'CREATED'
                     CHECK (status IN ('CREATED','PAID','CANCELLED','EXPIRED','COMPLETED')),
    order_name       TEXT        NOT NULL,
    items_krw        BIGINT      NOT NULL CHECK (items_krw > 0),
    shipping_krw     BIGINT      NOT NULL CHECK (shipping_krw >= 0),
    total_krw        BIGINT      NOT NULL CHECK (total_krw = items_krw + shipping_krw),
    ship_to          JSONB       NOT NULL,                 -- address snapshot at order time
    created_at       TIMESTAMPTZ NOT NULL DEFAULT now(),
    paid_at          TIMESTAMPTZ,
    cancelled_at     TIMESTAMPTZ
);
CREATE INDEX orders_user ON orders (user_id, id DESC);
CREATE INDEX orders_unpaid ON orders (created_at) WHERE status = 'CREATED';

CREATE TABLE order_items (
    id              BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    order_id        BIGINT      NOT NULL REFERENCES orders(id),
    product_id      BIGINT      NOT NULL REFERENCES products(id),
    seller_id       BIGINT      NOT NULL REFERENCES users(id),
    title           TEXT        NOT NULL,
    image           TEXT,
    unit_price_krw  BIGINT      NOT NULL CHECK (unit_price_krw > 0),
    qty             INT         NOT NULL CHECK (qty > 0),
    status          TEXT        NOT NULL DEFAULT 'PENDING'
                    CHECK (status IN ('PENDING','PREPARING','SHIPPED','DELIVERED','CANCELLED')),
    carrier         TEXT,
    tracking_no     TEXT,
    shipped_at      TIMESTAMPTZ,
    delivered_at    TIMESTAMPTZ
);
CREATE INDEX order_items_order ON order_items (order_id);
CREATE INDEX order_items_seller ON order_items (seller_id, id DESC);

CREATE TABLE payments (
    id           BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    order_id     BIGINT      NOT NULL UNIQUE REFERENCES orders(id),
    payment_key  TEXT        NOT NULL UNIQUE,
    method       TEXT,
    status       TEXT        NOT NULL,                     -- Toss status: DONE, CANCELED, PARTIAL_CANCELED, ...
    amount_krw   BIGINT      NOT NULL,
    approved_at  TIMESTAMPTZ,
    receipt_url  TEXT,
    updated_at   TIMESTAMPTZ NOT NULL DEFAULT now()
);

INSERT INTO system_settings (key, value, critical) VALUES
    ('shipping.feeKrw',          '3000',  FALSE),
    ('shipping.freeOverKrw',     '30000', FALSE),
    ('orders.unpaidTtlMinutes',  '30',    TRUE);
