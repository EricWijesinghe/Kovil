-- Return evidence photos reference a READY RETURN media upload (MediaApi) instead of a raw storage key.
-- The old key-prefix check let any buyer name any object; the column is renamed, not dropped, so existing rows survive.
ALTER TABLE return_photo DROP CONSTRAINT return_photo_s3_key_check;
ALTER TABLE return_photo RENAME COLUMN s3_key TO media_id;
ALTER TABLE return_photo ADD CONSTRAINT return_photo_media_id_check
    CHECK (media_id ~ '^[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}$'
           OR media_id ~ '^returns/');
