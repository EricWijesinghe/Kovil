-- Seller coupons (phase 2, seller center): stop keeps issued coupons usable, issuance method, and the
-- order subtotal each redemption applied to (coupon order sales on the seller coupon list).
ALTER TABLE promo_coupon DROP CONSTRAINT promo_coupon_status_check;
ALTER TABLE promo_coupon ADD CONSTRAINT promo_coupon_status_check
    CHECK (status IN ('ACTIVE','PAUSED','STOPPED'));
ALTER TABLE promo_coupon ADD COLUMN issuance TEXT NOT NULL DEFAULT 'CODE'
    CHECK (issuance IN ('DOWNLOAD','FOLLOW','CODE'));
ALTER TABLE promo_redemption ADD COLUMN eligible_krw BIGINT NOT NULL DEFAULT 0 CHECK (eligible_krw >= 0);
