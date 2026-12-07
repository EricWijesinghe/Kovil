-- Stale-payout redispatch claims rows under a lease so two nodes never build overlapping batches.
ALTER TABLE payout ADD COLUMN dispatch_lease_until TIMESTAMPTZ;
