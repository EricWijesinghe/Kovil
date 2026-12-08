-- V2032: seller period discounts (M-29, S-16). While ACTIVE the discount rewrites the product's
-- price_krw and compare_at_krw; at ends_at it restores them. pre_discount_price_krw is the selling
-- price at creation (the "last sale price"), so a discount cannot inflate the list price.
SET lock_timeout = '3s';

CREATE TABLE seller_period_discount (
    id                     UUID        PRIMARY KEY,
    product_public_id      UUID        NOT NULL,
    seller_user_id         BIGINT      NOT NULL,
    percent                INT         NOT NULL CHECK (percent BETWEEN 1 AND 90),
    pre_discount_price_krw BIGINT      NOT NULL CHECK (pre_discount_price_krw > 0),
    prior_compare_at_krw   BIGINT,
    starts_at              TIMESTAMPTZ NOT NULL,
    ends_at                TIMESTAMPTZ NOT NULL,
    status                 TEXT        NOT NULL DEFAULT 'SCHEDULED'
        CHECK (status IN ('SCHEDULED','ACTIVE','ENDED','CANCELLED')),
    created_at             TIMESTAMPTZ NOT NULL DEFAULT now(),
    CHECK (ends_at > starts_at)
);

-- At most one open (scheduled or active) discount per product.
CREATE UNIQUE INDEX seller_period_discount_open_uq
    ON seller_period_discount (product_public_id) WHERE status IN ('SCHEDULED','ACTIVE');
CREATE INDEX seller_period_discount_due
    ON seller_period_discount (starts_at, ends_at) WHERE status IN ('SCHEDULED','ACTIVE');
CREATE INDEX seller_period_discount_product
    ON seller_period_discount (product_public_id, created_at);
