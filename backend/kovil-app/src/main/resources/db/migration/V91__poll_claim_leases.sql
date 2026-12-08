-- T09-01: claim leases so 2+ instances never poll the same payout or build the same export.
-- Claimers take rows with FOR UPDATE SKIP LOCKED and stamp a lease; the lease keeps the row
-- out of the next claim after the transaction (and its row lock) ends.
ALTER TABLE payout ADD COLUMN poll_lease_until TIMESTAMPTZ;
ALTER TABLE personal_data_export ADD COLUMN claim_until TIMESTAMPTZ;
