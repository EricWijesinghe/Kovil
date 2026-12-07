-- V36 (F12-01): indexes for search v1 filters and sorts. Forward-only, index-only.
-- Color filter and facet: variant lookup by colour alone (V9 unique key starts with product_id).
CREATE INDEX product_variant_color ON product_variant (color);
-- Popularity sort: count of order lines per variant. order_lines has an index on order_id only.
CREATE INDEX order_lines_sku ON order_lines (sku_id);
