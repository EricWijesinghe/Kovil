-- A-20: staff community moderation (hide or delete reported posts) and the posting restriction
-- sanction. The sanction kind check is widened in place; any check that names the kind column is
-- replaced so the constraint names do not have to be known up front.
INSERT INTO permission (code, description) VALUES
    ('community:moderate', 'Review reported community posts and hide or delete them')
ON CONFLICT (code) DO NOTHING;

INSERT INTO role_permission (role, permission) VALUES
    ('STAFF',     'community:moderate'),
    ('ADMIN',     'community:moderate'),
    ('DEVELOPER', 'community:moderate')
ON CONFLICT (role, permission) DO NOTHING;

DO $$
DECLARE
    c RECORD;
BEGIN
    FOR c IN SELECT conname FROM pg_constraint
              WHERE conrelid = 'trust_sanction'::regclass
                AND contype = 'c'
                AND pg_get_constraintdef(oid) LIKE '%kind%'
    LOOP
        EXECUTE format('ALTER TABLE trust_sanction DROP CONSTRAINT %I', c.conname);
    END LOOP;
END $$;

ALTER TABLE trust_sanction ADD CONSTRAINT trust_sanction_kind_check
    CHECK (kind IN ('WARN','LISTING_REMOVAL','SELLING_SUSPENSION','ACCOUNT_SUSPENSION','POSTING_RESTRICTION'));
ALTER TABLE trust_sanction ADD CONSTRAINT trust_sanction_subject_kind_check
    CHECK ((subject_type = 'PRODUCT' AND kind IN ('WARN','LISTING_REMOVAL'))
        OR (subject_type = 'USER' AND kind IN ('WARN','SELLING_SUSPENSION','ACCOUNT_SUSPENSION','POSTING_RESTRICTION')));
