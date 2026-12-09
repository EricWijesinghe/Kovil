-- S-29: exchange shipment tracking and the arrival clock for auto-refund (3 business days).
-- Forward-only. Depends on V16 (return_request).
SET lock_timeout = '3s';

ALTER TABLE return_request
    ADD COLUMN exchange_carrier_code TEXT,
    ADD COLUMN exchange_tracking_no  TEXT,
    ADD COLUMN received_at           TIMESTAMPTZ,
    ADD CONSTRAINT return_request_exchange_shipment_pair
        CHECK ((exchange_carrier_code IS NULL) = (exchange_tracking_no IS NULL));

-- Sweep for RECEIVED returns whose inspection decision is overdue.
CREATE INDEX return_request_received_idx ON return_request (received_at) WHERE status = 'RECEIVED';
