-- flyway:executeInTransaction=false
-- Sales counter and best-seller windows filter on paid_at; built without locking order writes.
CREATE INDEX CONCURRENTLY IF NOT EXISTS orders_paid_at_idx ON orders (paid_at) WHERE paid_at IS NOT NULL;
