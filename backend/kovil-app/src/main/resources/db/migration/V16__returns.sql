-- V16: returns and exchanges (E07 / F07-02). Forward-only.
-- Depends on V11 (orders, seller_orders, order_lines) and V9 (product_variant).
SET lock_timeout = '3s';

CREATE TABLE return_request (
    id                  UUID        PRIMARY KEY,
    order_id            UUID        NOT NULL REFERENCES orders(id),
    seller_order_id     UUID        NOT NULL REFERENCES seller_orders(id),
    order_line_id       UUID        NOT NULL REFERENCES order_lines(id),
    buyer_id            BIGINT      NOT NULL REFERENCES users(id),
    seller_id           BIGINT      NOT NULL REFERENCES users(id),
    kind                TEXT        NOT NULL CHECK (kind IN ('RETURN','EXCHANGE')),
    reason_code         TEXT        NOT NULL CHECK (reason_code IN
                          ('SIZE_MISMATCH','DEFECTIVE','WRONG_ITEM','NOT_AS_DESCRIBED','CHANGED_MIND')),
    reason_note         TEXT        NOT NULL DEFAULT '' CHECK (char_length(reason_note) <= 500),
    qty                 INT         NOT NULL CHECK (qty >= 1),
    exchange_sku_id     BIGINT      REFERENCES product_variant(id),
    status              TEXT        NOT NULL CHECK (status IN
                          ('REQUESTED','REJECTED','APPROVED','PICKUP_SCHEDULED','RECEIVED',
                           'COMPLETED','INSPECTION_FAILED')),
    reject_reason       TEXT,
    pickup_carrier_code TEXT,
    pickup_tracking_no  TEXT,
    inspection_note     TEXT,
    refund_amount_krw   BIGINT      CHECK (refund_amount_krw IS NULL OR refund_amount_krw >= 0),
    replacement_line_id UUID        REFERENCES order_lines(id),
    requested_at        TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at          TIMESTAMPTZ NOT NULL DEFAULT now(),
    version             INT         NOT NULL DEFAULT 0,
    CHECK ((kind = 'EXCHANGE') = (exchange_sku_id IS NOT NULL))
);

-- One open request per order line (a second return of the same line is rejected by the DB).
CREATE UNIQUE INDEX return_request_open_line ON return_request (order_line_id)
    WHERE status IN ('REQUESTED','APPROVED','PICKUP_SCHEDULED','RECEIVED');
CREATE INDEX return_request_seller ON return_request (seller_id, status, requested_at DESC);
CREATE INDEX return_request_order ON return_request (order_id, requested_at DESC);
CREATE INDEX return_request_seller_order ON return_request (seller_order_id)
    WHERE status IN ('REQUESTED','APPROVED','PICKUP_SCHEDULED','RECEIVED');

-- Photo evidence: S3 object keys only, never bytes or public URLs.
CREATE TABLE return_photo (
    return_id   UUID     NOT NULL REFERENCES return_request(id) ON DELETE CASCADE,
    position    SMALLINT NOT NULL CHECK (position BETWEEN 1 AND 5),
    s3_key      TEXT     NOT NULL CHECK (s3_key ~ '^returns/[A-Za-z0-9._/-]{1,300}$'),
    PRIMARY KEY (return_id, position)
);

INSERT INTO permission (code, description) VALUES
    ('return:request',      'Buyer: request a return or exchange on own order lines'),
    ('return:read',         'Buyer: read own return requests'),
    ('seller:return:read',  'Seller: list own return requests'),
    ('seller:return:write', 'Seller: approve, reject, schedule pickup, inspect own returns')
ON CONFLICT (code) DO NOTHING;
INSERT INTO role_permission (role, permission) VALUES
    ('CUSTOMER', 'return:request'),
    ('CUSTOMER', 'return:read'),
    ('SELLER',   'seller:return:read'),
    ('SELLER',   'seller:return:write')
ON CONFLICT (role, permission) DO NOTHING;
