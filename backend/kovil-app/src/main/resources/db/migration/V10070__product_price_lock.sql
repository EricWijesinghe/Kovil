-- V10070: a product with an open seller period discount (S-16) has its price locked, so a seller
-- price edit (S-15) cannot be silently overwritten when the discount ends.
SET lock_timeout = '3s';

ALTER TABLE products ADD COLUMN price_locked BOOLEAN NOT NULL DEFAULT FALSE;

UPDATE products
   SET price_locked = TRUE
 WHERE public_id IN (
       SELECT product_public_id FROM seller_period_discount WHERE status IN ('SCHEDULED','ACTIVE'));
