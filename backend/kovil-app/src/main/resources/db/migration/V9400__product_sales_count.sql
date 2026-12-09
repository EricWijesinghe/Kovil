-- Paid units per product, maintained by SalesCountRefresh (catalog). Replaces the per-row correlated
-- count(*) popularity sort. Same paid-order rule as SalesCountRefresh; backfilled once here.
CREATE TABLE product_sales_count (
    product_id  BIGINT      PRIMARY KEY REFERENCES products(id) ON DELETE CASCADE,
    sold_qty    BIGINT      NOT NULL DEFAULT 0 CHECK (sold_qty >= 0),
    updated_at  TIMESTAMPTZ NOT NULL DEFAULT now()
);

INSERT INTO product_sales_count (product_id, sold_qty)
SELECT v.product_id, sum(ol.qty)
FROM order_lines ol
JOIN orders o ON o.id = ol.order_id
JOIN product_variant v ON v.id = ol.sku_id
WHERE o.paid_at IS NOT NULL
  AND o.status NOT IN ('PENDING_PAYMENT', 'CANCELLED', 'REFUNDED')
GROUP BY v.product_id;
