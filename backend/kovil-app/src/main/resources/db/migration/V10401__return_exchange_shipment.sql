-- S-29: after a passed EXCHANGE inspection the seller ships the replacement on its own waybill.
-- Carrier is a CarrierCode enum name; the three columns are set together, once.
SET lock_timeout = '3s';

ALTER TABLE return_request
  ADD COLUMN exchange_carrier_code TEXT,
  ADD COLUMN exchange_tracking_no  TEXT CHECK (exchange_tracking_no ~ '^[A-Za-z0-9-]{4,40}$'),
  ADD COLUMN exchange_shipped_at   TIMESTAMPTZ,
  ADD CONSTRAINT return_request_exchange_shipment_check CHECK (
    (exchange_carrier_code IS NULL AND exchange_tracking_no IS NULL AND exchange_shipped_at IS NULL)
    OR (kind = 'EXCHANGE' AND exchange_carrier_code IS NOT NULL
        AND exchange_tracking_no IS NOT NULL AND exchange_shipped_at IS NOT NULL));

-- One waybill ships one exchange; the service checks first, this index closes the race.
CREATE UNIQUE INDEX return_request_exchange_waybill
  ON return_request (exchange_carrier_code, exchange_tracking_no)
  WHERE exchange_tracking_no IS NOT NULL;
