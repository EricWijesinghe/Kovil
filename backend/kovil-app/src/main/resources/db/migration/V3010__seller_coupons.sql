-- F15 seller coupons: issuance mode, stop-issuing switch, >70% review flag, product targets and
-- expiry notification marker. Stopping issuance never revokes wallet coupons (see PromoService).

ALTER TABLE promo_coupon
    ADD COLUMN issuance_mode TEXT    NOT NULL DEFAULT 'CLAIM'
        CHECK (issuance_mode IN ('CLAIM','FOLLOW','DISTRIBUTION')),
    ADD COLUMN issuance_open BOOLEAN NOT NULL DEFAULT TRUE,
    ADD COLUMN needs_review  BOOLEAN NOT NULL DEFAULT FALSE;

CREATE INDEX promo_coupon_review_idx ON promo_coupon (created_at) WHERE needs_review;

CREATE TABLE promo_coupon_product (
    coupon_id          UUID NOT NULL REFERENCES promo_coupon(id),
    product_public_id  UUID NOT NULL,
    PRIMARY KEY (coupon_id, product_public_id)
);

ALTER TABLE promo_wallet ADD COLUMN expiry_notified_at TIMESTAMPTZ;
