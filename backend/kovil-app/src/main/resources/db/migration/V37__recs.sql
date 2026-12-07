-- F12-02 rule-based recommendations. Co-view reads analytics_event (V35); co-purchase reads order_items.
-- product_related is rebuilt nightly by RecsService.rebuild().
CREATE TABLE product_related (
    product_id          BIGINT      NOT NULL REFERENCES products(id) ON DELETE CASCADE,
    rank                INT         NOT NULL CHECK (rank > 0),
    related_product_id  BIGINT      NOT NULL REFERENCES products(id) ON DELETE CASCADE,
    source              TEXT        NOT NULL CHECK (source IN ('CO_PURCHASE','CO_VIEW','CATEGORY_BESTSELLER')),
    score               BIGINT      NOT NULL DEFAULT 0,
    computed_at         TIMESTAMPTZ NOT NULL DEFAULT now(),
    PRIMARY KEY (product_id, rank),
    CHECK (product_id <> related_product_id)
);
