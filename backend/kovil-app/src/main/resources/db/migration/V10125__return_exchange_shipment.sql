-- S-29: exchange shipment step, inspection-passed hold, and receipt time for the 3-business-day auto refund.
-- Forward-only. Replaces the status CHECK and the open-line indexes so INSPECTION_PASSED stays open.
SET lock_timeout = '3s';

ALTER TABLE return_request DROP CONSTRAINT return_request_status_check;
ALTER TABLE return_request ADD CONSTRAINT return_request_status_check CHECK (status IN
    ('REQUESTED','REJECTED','APPROVED','PICKUP_SCHEDULED','RECEIVED','INSPECTION_PASSED',
     'COMPLETED','INSPECTION_FAILED'));

DROP INDEX return_request_open_line;
CREATE UNIQUE INDEX return_request_open_line ON return_request (order_line_id)
    WHERE status IN ('REQUESTED','APPROVED','PICKUP_SCHEDULED','RECEIVED','INSPECTION_PASSED');
DROP INDEX return_request_seller_order;
CREATE INDEX return_request_seller_order ON return_request (seller_order_id)
    WHERE status IN ('REQUESTED','APPROVED','PICKUP_SCHEDULED','RECEIVED','INSPECTION_PASSED');

ALTER TABLE return_request ADD COLUMN received_at TIMESTAMPTZ;
ALTER TABLE return_request ADD COLUMN exchange_carrier_code TEXT;
ALTER TABLE return_request ADD COLUMN exchange_tracking_no TEXT;

-- Auto-refund sweep: RETURN rows received and waiting on the seller's confirmation.
CREATE INDEX return_request_received ON return_request (received_at)
    WHERE status = 'RECEIVED' AND kind = 'RETURN';
