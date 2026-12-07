package com.kovil.catalog.internal;

import java.util.LinkedHashMap;
import java.util.Map;
import org.springframework.jdbc.core.simple.JdbcClient;

/**
 * Shared WHERE clause, sort expression and bound parameters for the LIVE listing and its facets.
 * Every user value is a bound parameter; the only SQL fragments are fixed strings.
 */
final class ProductSearchSql {

  // shortcut: assumed free-shipping threshold, no shipping fee policy exists yet; confirm with ops
  // before launch
  static final long FREE_SHIPPING_MIN_KRW = 50_000L;

  private static final String SUBTREE =
      "WITH RECURSIVE tree AS (SELECT id FROM categories WHERE id = :catId"
          + " UNION ALL SELECT c.id FROM categories c JOIN tree t ON c.parent_id = t.id) SELECT id FROM tree";
  private static final String TEXT_MATCH =
      " AND (p.search_doc @@ plainto_tsquery('simple', :q) OR p.title % :q OR p.brand % :q"
          + " OR p.title ILIKE :like OR p.brand ILIKE :like)";
  private static final String POPULAR_EXPR =
      "(SELECT count(*) FROM order_lines ol JOIN product_variant v ON v.id = ol.sku_id"
          + " WHERE v.product_id = p.id)";
  private static final String RELEVANCE_EXPR =
      "round((ts_rank(p.search_doc, plainto_tsquery('simple', :q)) + similarity(p.title, :q))::numeric, 6)";

  private ProductSearchSql() {}

  /** WHERE clause starting with " WHERE ..." and the parameters it references. */
  record Filter(String where, Map<String, Object> params) {}

  static Filter filter(ProductQuery q) {
    StringBuilder sql = new StringBuilder(" WHERE p.status = 'LIVE'");
    Map<String, Object> params = new LinkedHashMap<>();
    if (q.categoryId() != null) {
      sql.append(" AND p.category_id IN (").append(SUBTREE).append(")");
      params.put("catId", q.categoryId());
    }
    if (q.text() != null) {
      sql.append(TEXT_MATCH);
      params.put("q", q.text());
      params.put("like", "%" + SearchText.escapeLike(q.text()) + "%");
    }
    if (q.fit() != null) {
      sql.append(" AND p.fit = :fit");
      params.put("fit", q.fit());
    }
    if (q.size() != null) {
      sql.append(
          " AND EXISTS (SELECT 1 FROM product_variant v WHERE v.product_id = p.id AND v.size = :size)");
      params.put("size", q.size());
    }
    if (q.color() != null) {
      sql.append(
          " AND EXISTS (SELECT 1 FROM product_variant v WHERE v.product_id = p.id AND v.color = :color)");
      params.put("color", q.color());
    }
    if (q.minPrice() != null) {
      sql.append(" AND p.price_krw >= :minPrice");
      params.put("minPrice", q.minPrice());
    }
    if (q.maxPrice() != null) {
      sql.append(" AND p.price_krw <= :maxPrice");
      params.put("maxPrice", q.maxPrice());
    }
    if (q.freeShipping()) {
      sql.append(" AND p.price_krw >= :freeShipMin");
      params.put("freeShipMin", FREE_SHIPPING_MIN_KRW);
    }
    return new Filter(sql.toString(), params);
  }

  /**
   * Per-row sort value. RELEVANCE without a text query degrades to a constant (service avoids it).
   */
  static String sortValue(ProductQuery q) {
    return switch (q.sort()) {
      case NEWEST -> "p.created_at";
      case PRICE_ASC, PRICE_DESC -> "p.price_krw";
      case POPULAR -> POPULAR_EXPR;
      case RELEVANCE -> q.text() == null ? "0" : RELEVANCE_EXPR;
    };
  }

  static JdbcClient.StatementSpec bind(JdbcClient.StatementSpec spec, Map<String, Object> params) {
    var s = spec;
    for (Map.Entry<String, Object> e : params.entrySet()) {
      s = s.param(e.getKey(), e.getValue());
    }
    return s;
  }
}
