-- Dispatch-deadline delay notice (C-49): the time the buyer was told, once per seller group.
ALTER TABLE seller_orders ADD COLUMN ship_delay_notified_at TIMESTAMPTZ;
CREATE INDEX seller_orders_ship_delay_due ON seller_orders (status)
  WHERE ship_delay_notified_at IS NULL;
