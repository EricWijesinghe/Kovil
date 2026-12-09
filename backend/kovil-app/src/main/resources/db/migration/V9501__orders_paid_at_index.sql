-- Sales counter and best-seller windows filter on paid_at.
-- shortcut: plain build takes SHARE lock on orders (blocks order writes while it runs); switch to CONCURRENTLY in its own non-transactional file once orders is large, CONCURRENTLY waits on lock timeouts in CI (V9501 failed lock_timeout twice).
CREATE INDEX IF NOT EXISTS orders_paid_at_idx ON orders (paid_at) WHERE paid_at IS NOT NULL;
