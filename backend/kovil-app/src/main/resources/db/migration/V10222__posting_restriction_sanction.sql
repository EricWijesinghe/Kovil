-- A-20: user sanction that blocks community posts and comments (writing restriction).
-- Replaces the table CHECKs that name the sanction kinds. Their names are generated, so they are
-- found by definition rather than by name.
SET lock_timeout = '3s';

DO $$
DECLARE c record;
BEGIN
    FOR c IN SELECT conname FROM pg_constraint
             WHERE conrelid = 'trust_sanction'::regclass AND contype = 'c'
               AND pg_get_constraintdef(oid) LIKE '%SELLING_SUSPENSION%'
    LOOP
        EXECUTE format('ALTER TABLE trust_sanction DROP CONSTRAINT %I', c.conname);
    END LOOP;
END $$;

ALTER TABLE trust_sanction ADD CONSTRAINT trust_sanction_kind_check CHECK (kind IN (
    'WARN','LISTING_REMOVAL','SELLING_SUSPENSION','ACCOUNT_SUSPENSION','POSTING_RESTRICTION'));
ALTER TABLE trust_sanction ADD CONSTRAINT trust_sanction_subject_kind_check CHECK (
    (subject_type = 'PRODUCT' AND kind IN ('WARN','LISTING_REMOVAL'))
    OR (subject_type = 'USER' AND kind IN ('WARN','SELLING_SUSPENSION','ACCOUNT_SUSPENSION','POSTING_RESTRICTION')));
