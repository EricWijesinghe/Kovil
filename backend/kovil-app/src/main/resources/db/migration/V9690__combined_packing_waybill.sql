-- V9690: one waybill may cover several seller groups of the same buyer and address (combined packing).
-- Uniqueness moves from the carrier waybill alone to (group, waybill). Forward-only.
SET lock_timeout = '3s';

ALTER TABLE shipment DROP CONSTRAINT IF EXISTS shipment_carrier_code_tracking_no_key;
ALTER TABLE shipment ADD CONSTRAINT shipment_group_waybill_uq UNIQUE (seller_order_id, carrier_code, tracking_no);
