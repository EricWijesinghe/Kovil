-- A-19: coupon and point coverage per seller line, the part of the buyer discount Kovil bears.
-- shortcut: lines created before this migration keep 0, so their coverage is not in weekly statements.
SET lock_timeout = '3s';

ALTER TABLE seller_settlement ADD COLUMN coverage_krw BIGINT NOT NULL DEFAULT 0;
