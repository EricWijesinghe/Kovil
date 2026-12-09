-- Community photos (OOTD and question) go through the media pipeline like chat photos (C-64).
ALTER TABLE media_asset DROP CONSTRAINT media_asset_purpose_check;
ALTER TABLE media_asset ADD CONSTRAINT media_asset_purpose_check
    CHECK (purpose IN ('PRODUCT','REVIEW','RETURN','SELLER_DOC','SUPPORT','CHAT','COMMUNITY'));
