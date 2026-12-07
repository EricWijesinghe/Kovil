-- ADR-MRP-1 rev.1: cumulative coupon recovery kept from the buyer on partial returns. Forward-only.
SET lock_timeout = '3s';

ALTER TABLE payment
    ADD COLUMN retained_krw BIGINT NOT NULL DEFAULT 0 CHECK (retained_krw >= 0);
