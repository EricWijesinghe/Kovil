-- Seller penalty ledger (#241, #334). A WARNING row is written per sold-out rule breach;
-- an EXPOSURE_BLOCK row limits new product exposure until expires_at.
CREATE TABLE seller_penalty (
    id             BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    seller_user_id BIGINT      NOT NULL REFERENCES users(id),
    kind           TEXT        NOT NULL CHECK (kind IN ('SOLD_OUT_WARNING', 'EXPOSURE_BLOCK')),
    created_at     TIMESTAMPTZ NOT NULL DEFAULT now(),
    expires_at     TIMESTAMPTZ,
    CHECK (kind <> 'EXPOSURE_BLOCK' OR expires_at IS NOT NULL)
);

CREATE INDEX seller_penalty_seller_idx ON seller_penalty (seller_user_id, kind, created_at DESC);
