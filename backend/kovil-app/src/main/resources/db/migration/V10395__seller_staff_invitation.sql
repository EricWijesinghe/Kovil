-- Staff invitations (S-04). A row is a pending invitation until accepted_at is set; only accepted
-- memberships grant seller permissions. Rows created before this migration were already active.
ALTER TABLE seller_staff ADD COLUMN accepted_at TIMESTAMPTZ;
UPDATE seller_staff SET accepted_at = created_at;
CREATE INDEX seller_staff_pending_idx ON seller_staff (staff_user_id) WHERE accepted_at IS NULL;
