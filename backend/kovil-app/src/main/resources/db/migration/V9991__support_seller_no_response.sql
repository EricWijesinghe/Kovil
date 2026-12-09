-- Help item "The seller isn't responding" (goal 고-18): a new ORDER-scoped support category.
SET lock_timeout = '3s';

ALTER TABLE support_case DROP CONSTRAINT support_case_category_check;
ALTER TABLE support_case ADD CONSTRAINT support_case_category_check
    CHECK (category IN ('ORDER','DELIVERY','RETURN_EXCHANGE','PAYMENT','PRODUCT','ACCOUNT','OTHER','SELLER_NO_RESPONSE'));
