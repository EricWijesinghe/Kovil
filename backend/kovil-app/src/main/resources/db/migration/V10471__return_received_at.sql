-- BR-30: the time a returned item arrived back at the seller (반품 도착 확인). Starts the
-- 3-business-day auto refund clock. The real arrival of rows already RECEIVED is unknown, so
-- their clock starts at deploy: sellers get the full 3 business days, no surprise mass refund.
SET lock_timeout = '3s';

ALTER TABLE return_request ADD COLUMN received_at TIMESTAMPTZ;

UPDATE return_request SET received_at = now() WHERE status = 'RECEIVED';

CREATE INDEX return_request_auto_refund_due ON return_request (received_at, id)
    WHERE status = 'RECEIVED' AND kind = 'RETURN';
