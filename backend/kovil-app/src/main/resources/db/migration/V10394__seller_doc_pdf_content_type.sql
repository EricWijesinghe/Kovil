-- SELLER_DOC accepts PDF originals (kept private, never transcoded).
ALTER TABLE media_asset DROP CONSTRAINT media_asset_content_type_check;
ALTER TABLE media_asset ADD CONSTRAINT media_asset_content_type_check
    CHECK (content_type IN ('image/jpeg','image/png','image/webp','application/pdf'));
