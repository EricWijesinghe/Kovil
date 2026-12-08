-- ADM-15 / ADM-11: staff can stop a seller-funded coupon (terminal state, unusable at claim and checkout).
ALTER TABLE promo_coupon DROP CONSTRAINT promo_coupon_status_check;
ALTER TABLE promo_coupon ADD CONSTRAINT promo_coupon_status_check
    CHECK (status IN ('ACTIVE','PAUSED','STOPPED'));
