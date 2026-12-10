-- Manual 14-day new-product exposure block (EXPOSURE_BLOCK) on a seller account.
-- Replaces the kind-list CHECK constraints from V63 so the new kind is accepted.
DO $$
DECLARE c record;
BEGIN
  FOR c IN
    SELECT conname FROM pg_constraint
    WHERE conrelid = 'trust_sanction'::regclass AND contype = 'c'
      AND pg_get_constraintdef(oid) LIKE '%SELLING_SUSPENSION%'
  LOOP
    EXECUTE format('ALTER TABLE trust_sanction DROP CONSTRAINT %I', c.conname);
  END LOOP;
END $$;

ALTER TABLE trust_sanction ADD CONSTRAINT trust_sanction_kind_check
    CHECK (kind IN ('WARN','LISTING_REMOVAL','SELLING_SUSPENSION','ACCOUNT_SUSPENSION','EXPOSURE_BLOCK'));
ALTER TABLE trust_sanction ADD CONSTRAINT trust_sanction_kind_subject_check
    CHECK ((subject_type = 'PRODUCT' AND kind IN ('WARN','LISTING_REMOVAL'))
        OR (subject_type = 'USER' AND kind IN ('WARN','SELLING_SUSPENSION','ACCOUNT_SUSPENSION','EXPOSURE_BLOCK')));
ALTER TABLE trust_sanction ADD CONSTRAINT trust_sanction_exposure_expiry_check
    CHECK (kind <> 'EXPOSURE_BLOCK' OR expires_at IS NOT NULL);
