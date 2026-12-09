-- Facet counts for listings without text or attribute filters (landing and category pages).
-- Refreshed every 60 s CONCURRENTLY by FacetViewRefresh (flag kovil.scale.facet-mv.enabled).
-- Every product has one category, so counts are additive across a category subtree.
CREATE MATERIALIZED VIEW product_facet_counts AS
SELECT 'SIZE' AS kind, p.category_id, v.size AS value, count(DISTINCT p.id) AS n
  FROM products p JOIN product_variant v ON v.product_id = p.id
 WHERE p.status = 'LIVE' AND p.category_id IS NOT NULL
 GROUP BY p.category_id, v.size
UNION ALL
SELECT 'COLOR', p.category_id, v.color, count(DISTINCT p.id)
  FROM products p JOIN product_variant v ON v.product_id = p.id
 WHERE p.status = 'LIVE' AND p.category_id IS NOT NULL
 GROUP BY p.category_id, v.color
UNION ALL
SELECT 'FIT', p.category_id, p.fit, count(*)
  FROM products p
 WHERE p.status = 'LIVE' AND p.category_id IS NOT NULL
 GROUP BY p.category_id, p.fit
UNION ALL
SELECT 'CATEGORY', p.category_id, c.slug, count(*)
  FROM products p JOIN categories c ON c.id = p.category_id
 WHERE p.status = 'LIVE'
 GROUP BY p.category_id, c.slug
WITH DATA;

CREATE UNIQUE INDEX product_facet_counts_key ON product_facet_counts (kind, category_id, value);

-- V9501 builds CONCURRENTLY, which must stay alone in a non-transactional file, so raise the
-- session lock_timeout here (transactional file, plain SET persists for the connection).
SET lock_timeout = '60s';
