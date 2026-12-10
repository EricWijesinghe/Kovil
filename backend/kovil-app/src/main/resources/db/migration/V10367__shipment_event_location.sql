-- Scan place per tracking event, so the buyer timeline shows where each step happened.
ALTER TABLE shipment_event ADD COLUMN location TEXT;
