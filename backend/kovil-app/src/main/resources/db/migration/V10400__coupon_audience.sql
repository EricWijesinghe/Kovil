-- 쿠폰 대상 (prototype a-coupons, A-11): everyone, members who finished the style survey, or one
-- seller's products. Coupons stay KOVIL-funded; SELLER audience reuses seller_user_id as the scope.

ALTER TABLE promo_coupon ADD COLUMN audience TEXT NOT NULL DEFAULT 'ALL'
    CHECK (audience IN ('ALL', 'SURVEY_COMPLETE', 'SELLER'));
ALTER TABLE promo_coupon ADD CONSTRAINT promo_coupon_seller_audience_check
    CHECK (audience <> 'SELLER' OR seller_user_id IS NOT NULL);

CREATE INDEX promo_coupon_audience_live_idx ON promo_coupon (audience, ends_at)
    WHERE status = 'ACTIVE' AND audience <> 'ALL';
