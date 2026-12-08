-- Admin points console (A-12, A-13). Manual grants get their own kind; reclaims reuse REVERSE_EARN.
ALTER TABLE points_journal DROP CONSTRAINT points_journal_kind_check;
ALTER TABLE points_journal ADD CONSTRAINT points_journal_kind_check CHECK (kind IN
    ('EARN_PURCHASE','EARN_CHECKIN','EARN_REFERRAL','SPEND_CHECKOUT','EXPIRE','REVERSE_EARN','RESTORE_SPEND',
     'EARN_PRICE_PROTECTION','EARN_REVIEW','EARN_OOTD','EARN_COMMENT','ADMIN_GRANT'));

INSERT INTO permission (code, description) VALUES
    ('points:admin:read',  'Read point policy, totals and per-member point history'),
    ('points:admin:write', 'Manually grant or reclaim member points')
ON CONFLICT (code) DO NOTHING;

INSERT INTO role_permission (role, permission) VALUES
    ('ADMIN',     'points:admin:read'),
    ('ADMIN',     'points:admin:write'),
    ('DEVELOPER', 'points:admin:read'),
    ('DEVELOPER', 'points:admin:write')
ON CONFLICT DO NOTHING;
