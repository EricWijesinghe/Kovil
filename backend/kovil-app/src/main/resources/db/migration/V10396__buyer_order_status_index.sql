-- Buyer order list with the status chip filter: keyset order (created_at, id) per buyer and status.
CREATE INDEX IF NOT EXISTS orders_buyer_status_created_idx
    ON orders (buyer_id, status, created_at DESC, id DESC);
