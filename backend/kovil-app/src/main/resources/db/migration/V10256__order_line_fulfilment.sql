SET lock_timeout = '3s';

-- Per-item fulfilment: a line can ship on its own waybill. Additive and nullable. NULL status means
-- the line follows its seller group's status; only items shipped on their own (or backfilled from a
-- shipped group) carry explicit values.
ALTER TABLE order_lines
    ADD COLUMN status       TEXT CHECK (status IN ('SHIPPED')),
    ADD COLUMN carrier_code TEXT,
    ADD COLUMN tracking_no  TEXT,
    ADD COLUMN shipped_at   TIMESTAMPTZ,
    ADD CONSTRAINT order_lines_shipped_fields CHECK (
        (status IS NULL AND carrier_code IS NULL AND tracking_no IS NULL AND shipped_at IS NULL)
        OR (status = 'SHIPPED' AND tracking_no IS NOT NULL AND carrier_code IS NOT NULL AND shipped_at IS NOT NULL));

-- Backfill from the group-level shipment: every line of a shipped group ships on the group waybill.
UPDATE order_lines ol
SET status = 'SHIPPED', carrier_code = so.carrier_code, tracking_no = so.tracking_no, shipped_at = so.shipped_at
FROM seller_orders so
WHERE so.id = ol.seller_order_id AND so.tracking_no IS NOT NULL AND so.shipped_at IS NOT NULL;

CREATE INDEX order_lines_tracking ON order_lines (carrier_code, tracking_no) WHERE tracking_no IS NOT NULL;
