-- Seller frequently used chat replies (S-26). Owner-scoped; capped per seller in the service layer.
CREATE TABLE seller_quick_reply (
    id          UUID        PRIMARY KEY,
    seller_id   BIGINT      NOT NULL REFERENCES users(id),
    body        VARCHAR(500) NOT NULL CHECK (char_length(btrim(body)) > 0),
    created_at  TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE INDEX seller_quick_reply_seller ON seller_quick_reply (seller_id, created_at);
