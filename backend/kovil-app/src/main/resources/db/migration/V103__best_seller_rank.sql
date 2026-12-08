-- Top-N best sellers per leaf category by paid units in the last 30 days.
-- Rebuilt nightly by BestSellerRankJob (catalog); empty until the first run, so BEST is off until then.
CREATE TABLE product_best_seller (
    product_id  BIGINT      PRIMARY KEY REFERENCES products(id),
    category_id BIGINT      NOT NULL REFERENCES categories(id),
    rank_no     INT         NOT NULL CHECK (rank_no >= 1),
    sold_qty    BIGINT      NOT NULL CHECK (sold_qty > 0),
    computed_at TIMESTAMPTZ NOT NULL DEFAULT now()
);
CREATE INDEX product_best_seller_category ON product_best_seller (category_id, rank_no);
