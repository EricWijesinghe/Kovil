-- OOTD photos go through the media module (purpose COMMUNITY). Posts store the media id, never a client key.
-- picked marks operator-seeded posts shown with the PICK tag; set by operators, not by members.
SET lock_timeout = '3s';

ALTER TABLE media_asset DROP CONSTRAINT media_asset_purpose_check;
ALTER TABLE media_asset ADD CONSTRAINT media_asset_purpose_check
    CHECK (purpose IN ('PRODUCT','REVIEW','RETURN','SELLER_DOC','SUPPORT','CHAT','COMMUNITY'));

ALTER TABLE community_post ADD COLUMN photo_media_id UUID;
ALTER TABLE community_post DROP COLUMN photo_key;
ALTER TABLE community_post ADD COLUMN picked BOOLEAN NOT NULL DEFAULT FALSE;
