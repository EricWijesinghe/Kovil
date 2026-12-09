SET lock_timeout = '3s';

-- Courier-facing delivery message in Korean (chips + building entrance code), rendered at checkout.
ALTER TABLE orders ADD COLUMN delivery_message_ko VARCHAR(300);
