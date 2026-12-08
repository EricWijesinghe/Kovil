-- Seller solution (ERP channel) integration (#271, #352). One connection per seller.
-- Only the SHA-256 of the API key is stored; the plaintext is returned once at issue or rotate.
CREATE TABLE seller_solution_integration (
    seller_user_id  BIGINT      PRIMARY KEY REFERENCES users(id),
    solution_name   TEXT        NOT NULL CHECK (char_length(solution_name) BETWEEN 1 AND 80),
    status          TEXT        NOT NULL CHECK (status IN ('CONNECTED', 'DISCONNECTED')),
    api_key_hash    TEXT        UNIQUE,
    api_key_prefix  TEXT,
    products_synced INTEGER     NOT NULL DEFAULT 0 CHECK (products_synced >= 0),
    stock_synced    INTEGER     NOT NULL DEFAULT 0 CHECK (stock_synced >= 0),
    tracking_synced INTEGER     NOT NULL DEFAULT 0 CHECK (tracking_synced >= 0),
    last_sync_at    TIMESTAMPTZ,
    created_at      TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at      TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE TABLE seller_solution_sync_error (
    id             BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    seller_user_id BIGINT      NOT NULL REFERENCES seller_solution_integration(seller_user_id) ON DELETE CASCADE,
    scope          TEXT        NOT NULL CHECK (scope IN ('PRODUCT', 'STOCK', 'ORDER', 'INVOICE', 'TRACKING')),
    message        TEXT        NOT NULL,
    occurred_at    TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE INDEX seller_solution_sync_error_seller_idx ON seller_solution_sync_error (seller_user_id, occurred_at DESC);
