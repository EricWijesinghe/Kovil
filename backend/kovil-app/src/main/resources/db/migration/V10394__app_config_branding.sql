-- Public app-config (GET /v1/public/app-config): branding, store links, support and legal values
-- the developer console edits at runtime. Rows are seeded with the registry defaults because the
-- settings save path locks existing rows only; store and brand keys were never seeded before, so
-- saving them failed. BRAND media holds the optional logo override (default logo stays bundled).
INSERT INTO system_settings (key, value, critical) VALUES
    ('store.name',                  '"KOVIL"',       FALSE),
    ('store.support_email',         '""',            FALSE),
    ('store.support_phone',         '""',            FALSE),
    ('store.support_hours',         '""',            FALSE),
    ('store.support_kakao_url',     '""',            FALSE),
    ('brand.primary_color',         '"#5B3FD6"',     FALSE),
    ('brand.action_color',          '"#FFB547"',     FALSE),
    ('brand.contrast_check',        'true',          TRUE),
    ('brand.logo_asset_id',         '""',            FALSE),
    ('brand.theme_preset',          '"kovil-glass"', FALSE),
    ('brand.social.instagram',      '""',            FALSE),
    ('brand.social.youtube',        '""',            FALSE),
    ('brand.social.tiktok',         '""',            FALSE),
    ('brand.social.x',              '""',            FALSE),
    ('brand.social.facebook',       '""',            FALSE),
    ('brand.social.kakao_channel',  '""',            FALSE),
    ('brand.social.blog',           '""',            FALSE),
    ('app.store.ios_url',           '""',            FALSE),
    ('app.store.android_url',       '""',            FALSE),
    ('legal.terms_url',             '""',            FALSE),
    ('legal.privacy_url',           '""',            FALSE),
    ('legal.seller_terms_url',      '""',            FALSE),
    ('legal.company_name',          '""',            FALSE),
    ('legal.ceo_name',              '""',            FALSE),
    ('legal.business_reg_no',       '""',            FALSE),
    ('legal.mail_order_no',         '""',            FALSE),
    ('legal.address',               '""',            FALSE)
ON CONFLICT (key) DO NOTHING;

ALTER TABLE media_asset DROP CONSTRAINT IF EXISTS media_asset_purpose_check;
ALTER TABLE media_asset ADD CONSTRAINT media_asset_purpose_check
    CHECK (purpose IN ('PRODUCT','REVIEW','RETURN','SELLER_DOC','SUPPORT','CHAT','COMMUNITY','BRAND'));
