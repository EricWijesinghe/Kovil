-- V65: widen shipment.carrier_code CHECK (V17) with KDEXP, DAESIN, ILYANG. Forward-only.
SET lock_timeout = '3s';

ALTER TABLE shipment DROP CONSTRAINT IF EXISTS shipment_carrier_code_check;
ALTER TABLE shipment ADD CONSTRAINT shipment_carrier_code_check CHECK (carrier_code IN
  ('CJ_LOGISTICS','HANJIN','LOTTE','EPOST','LOGEN','KDEXP','DAESIN','ILYANG'));
