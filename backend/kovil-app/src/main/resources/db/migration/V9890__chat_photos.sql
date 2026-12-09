-- C-33 chat photos: buyer or seller attaches up to 5 READY CHAT uploads to a message.
-- C-33 photo-only messages carry an empty body, so the body CHECK only caps length.
ALTER TABLE media_asset DROP CONSTRAINT media_asset_purpose_check;
ALTER TABLE media_asset ADD CONSTRAINT media_asset_purpose_check
    CHECK (purpose IN ('PRODUCT','REVIEW','RETURN','SELLER_DOC','SUPPORT','CHAT'));

ALTER TABLE chat_message DROP CONSTRAINT chat_message_body_check;
ALTER TABLE chat_message ADD CONSTRAINT chat_message_body_check CHECK (char_length(body) <= 2000);

CREATE TABLE chat_message_photo (
    message_id  UUID        NOT NULL REFERENCES chat_message(id),
    media_id    UUID        NOT NULL REFERENCES media_asset(id),
    position    SMALLINT    NOT NULL CHECK (position BETWEEN 1 AND 5),
    PRIMARY KEY (message_id, media_id),
    CONSTRAINT chat_message_photo_position UNIQUE (message_id, position)
);
