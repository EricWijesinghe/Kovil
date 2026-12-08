-- flyway:executeInTransaction=false
-- Sales counter and best-seller windows filter on paid_at; built without locking order writes.
-- The repo default lock_timeout (3s, set by earlier migrations on this session) is too short for
-- CONCURRENTLY to wait out other transactions on orders; a timeout here fails startup (image-smoke).
SET lock_timeout = '60s';
CREATE INDEX CONCURRENTLY IF NOT EXISTS orders_paid_at_idx ON orders (paid_at) WHERE paid_at IS NOT NULL;
RESET lock_timeout;
