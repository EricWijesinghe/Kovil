-- Dispatch-deadline alerts per seller group (S-22). One row per kind; the primary key keeps each alert to one send.
CREATE TABLE ship_deadline_alert (
  seller_order_id UUID NOT NULL REFERENCES seller_orders(id),
  kind TEXT NOT NULL CHECK (kind IN ('WARNING', 'OVERDUE')),
  created_at TIMESTAMPTZ NOT NULL,
  PRIMARY KEY (seller_order_id, kind)
);
