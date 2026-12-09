-- C-55/C-56: shipping-delay claim reason (seller pays). Widens the V16 reason_code check.
SET lock_timeout = '3s';

ALTER TABLE return_request DROP CONSTRAINT return_request_reason_code_check;
ALTER TABLE return_request ADD CONSTRAINT return_request_reason_code_check CHECK (reason_code IN
    ('SIZE_MISMATCH','DEFECTIVE','WRONG_ITEM','NOT_AS_DESCRIBED','CHANGED_MIND','ARRIVED_LATE'));
