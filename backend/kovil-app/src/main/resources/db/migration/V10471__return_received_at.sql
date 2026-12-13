-- BR-30: the time a returned item arrived back at the seller (반품 도착 확인). Starts the
-- 3-business-day auto refund clock. Rows already RECEIVED take their last update as arrival.
SET lock_timeout = '3s';

ALTER TABLE return_request ADD COLUMN received_at TIMESTAMPTZ;

UPDATE return_request SET received_at = updated_at WHERE status = 'RECEIVED';

CREATE INDEX return_request_auto_refund_due ON return_request (received_at, id)
    WHERE status = 'RECEIVED' AND kind = 'RETURN';
