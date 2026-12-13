-- BR-08: each seller group's buyer-paid shipping fee, stored so settlement can add it to the sale
-- amount (sale amount = items + shipping before coupon and points; fees are charged on it).
SET lock_timeout = '3s';

ALTER TABLE seller_orders
    ADD COLUMN shipping_krw BIGINT NOT NULL DEFAULT 0 CHECK (shipping_krw >= 0);

-- Backfill: a single-seller order's shipping belongs to that seller. Multi-seller splits were never
-- stored, so those rows stay 0. Existing seller_settlement rows keep their snapshot (pre-launch data).
UPDATE seller_orders so
   SET shipping_krw = o.shipping_krw
  FROM orders o
 WHERE o.id = so.order_id
   AND o.shipping_krw > 0
   AND NOT EXISTS (SELECT 1 FROM seller_orders x WHERE x.order_id = so.order_id AND x.id <> so.id);
