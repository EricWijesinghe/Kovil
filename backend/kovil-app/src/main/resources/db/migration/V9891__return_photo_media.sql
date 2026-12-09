-- C-33 claim photos: evidence is a RETURN media upload (owner-scoped, READY), not a client-chosen S3 key.
-- Existing rows keep their s3_key; new rows reference media_asset.
ALTER TABLE return_photo ALTER COLUMN s3_key DROP NOT NULL;
ALTER TABLE return_photo ADD COLUMN media_id UUID REFERENCES media_asset(id);
ALTER TABLE return_photo ADD CONSTRAINT return_photo_source CHECK (s3_key IS NOT NULL OR media_id IS NOT NULL);
