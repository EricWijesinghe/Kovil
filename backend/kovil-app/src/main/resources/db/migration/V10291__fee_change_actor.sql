-- A-10: fee history shows who changed a rate and when. Nullable: opening versions predate the columns.
ALTER TABLE fee_policy
    ADD COLUMN changed_by BIGINT REFERENCES users(id),
    ADD COLUMN changed_at TIMESTAMPTZ;

ALTER TABLE payment_method_fee_policy
    ADD COLUMN changed_by BIGINT REFERENCES users(id),
    ADD COLUMN changed_at TIMESTAMPTZ;
