-- V2034: lookup index for the duplicate waybill gate (carrier + tracking number). Forward-only.
-- Numbered after V2033 (V2014 would sort before already-applied migrations).
CREATE INDEX seller_orders_tracking ON seller_orders (carrier_code, tracking_no) WHERE tracking_no IS NOT NULL;
