-- Outbound waybill of the replacement item on an EXCHANGE (seller enters it when the return passes).
ALTER TABLE return_request ADD COLUMN exchange_carrier_code TEXT,
  ADD COLUMN exchange_tracking_no TEXT;
