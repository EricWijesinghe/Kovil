-- V19: review photos as object-store keys (P5, F12-03). Forward-only.
-- Keys are validated in the app to sit under reviews/{userId}/ so a user cannot attach another user's upload.
SET lock_timeout = '3s';

CREATE TABLE review_media (
    review_id   BIGINT NOT NULL REFERENCES review(id) ON DELETE CASCADE,
    position    SMALLINT NOT NULL CHECK (position BETWEEN 0 AND 4),
    storage_key TEXT   NOT NULL CHECK (char_length(storage_key) BETWEEN 1 AND 300),
    PRIMARY KEY (review_id, position),
    UNIQUE (review_id, storage_key)
);
