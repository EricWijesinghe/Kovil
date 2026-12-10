-- Community photos (operator seed posts) upload under their own purpose, public CDN variants.
SET lock_timeout = '3s';

ALTER TABLE media_asset DROP CONSTRAINT media_asset_purpose_check;
ALTER TABLE media_asset ADD CONSTRAINT media_asset_purpose_check
    CHECK (purpose IN ('PRODUCT','REVIEW','RETURN','SELLER_DOC','SUPPORT','CHAT','COMMUNITY'));
