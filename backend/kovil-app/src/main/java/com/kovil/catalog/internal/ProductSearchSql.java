package com.kovil.catalog.internal;

import java.util.LinkedHashMap;
import java.util.Map;
import org.springframework.jdbc.core.simple.JdbcClient;

/**
 * Shared WHERE clause, sort expression and bound parameters for the LIVE listing and its facets.
 * Every user value is a bound parameter; the only SQL fragments are fixed strings.
 */
final class ProductSearchSql {

  // shortcut: uncalibrated cosine floor and hybrid weight; re-tune with scripts/search-eval
  static final double SEMANTIC_MIN_SIM = 0.55d;
  static final double SEMANTIC_WEIGHT = 1.0d;

  static final String SUBTREE =
      "WITH RECURSIVE tree AS (SELECT id FROM categories WHERE id = :catId"
          + " UNION ALL SELECT c.id FROM categories c JOIN tree t ON c.parent_id = t.id) SELECT id FROM tree";
  private static final String TEXT_MATCH =
      " AND (p.search_doc @@ plainto_tsquery('simple', :q) OR p.title % :q OR p.brand % :q"
          + " OR p.title ILIKE :like OR p.brand ILIKE :like"
          + " OR p.title ILIKE :koLike OR p.brand ILIKE :koLike";
  private static final String SEMANTIC_MATCH =
      " OR (p.embedding IS NOT NULL AND 1 - (p.embedding <=> CAST(:qvec AS vector)) >= :minSim)";
  // legacy: correlated count over order_lines per candidate row; used until product_sales_count
  // exists
  private static final String POPULAR_EXPR =
      "(SELECT count(*) FROM order_lines ol JOIN product_variant v ON v.id = ol.sku_id"
          + " WHERE v.product_id = p.id)";
  // PK lookup on product_review_stats (maintained in the review write transaction)
  private static final String REVIEWS_EXPR =
      "COALESCE((SELECT prs.review_count FROM product_review_stats prs WHERE prs.product_id = p.id), 0)";
  // PK lookup maintained by SalesCountRefresh (kovil.scale.sales-count.enabled)
  private static final String POPULAR_SALES_EXPR =
      "COALESCE((SELECT psc.sold_qty FROM product_sales_count psc WHERE psc.product_id = p.id), 0)";
  private static final String RELEVANCE_EXPR =
      "round((ts_rank(p.search_doc, plainto_tsquery('simple', :q)) + similarity(p.title, :q))::numeric, 6)";
  // hybrid: FTS + trigram + cosine similarity to the query embedding (0 when no vector on the row)
  private static final String SEMANTIC_RELEVANCE_EXPR =
      "round((ts_rank(p.search_doc, plainto_tsquery('simple', :q)) + similarity(p.title, :q)"
          + " + :vecWeight * greatest(0, coalesce(1 - (p.embedding <=> CAST(:qvec AS vector)), 0)))"
          + "::numeric, 6)";

  private ProductSearchSql() {}

  /** WHERE clause starting with " WHERE ..." and the parameters it references. */
  record Filter(String where, Map<String, Object> params) {}

  /** Unfiltered by text or attributes: the facet view covers it exactly (category scope only). */
  static boolean isCategoryScopeOnly(ProductQuery q) {
    return q.text() == null
        && q.fit() == null
        && q.size() == null
        && q.color() == null
        && q.minPrice() == null
        && q.maxPrice() == null
        && !q.freeShipping();
  }

  /**
   * S-31: while a seller's 3-warning exposure block runs, products they registered after the block
   * started are left out of listings and search.
   */
  static final String NEW_PRODUCT_EXPOSURE_OPEN =
      " AND NOT EXISTS (SELECT 1 FROM seller_penalty sp WHERE sp.seller_user_id = p.seller_id"
          + " AND sp.kind = 'EXPOSURE_BLOCK' AND sp.expires_at > now()"
          + " AND p.created_at >= sp.created_at)";

  static Filter filter(ProductQuery q) {
    return filter(q, null);
  }

  /** vector: pgvector literal for hybrid matching, or null for pure FTS. */
  static Filter filter(ProductQuery q, String vector) {
    StringBuilder sql = new StringBuilder(" WHERE p.status = 'LIVE'" + NEW_PRODUCT_EXPOSURE_OPEN);
    Map<String, Object> params = new LinkedHashMap<>();
    if (q.categoryId() != null) {
      sql.append(" AND p.category_id IN (").append(SUBTREE).append(")");
      params.put("catId", q.categoryId());
    }
    if (q.text() != null) {
      addText(sql, params, q.text(), vector);
    }
    addAttributes(sql, params, q);
    return new Filter(sql.toString(), params);
  }

  private static void addText(
      StringBuilder sql, Map<String, Object> params, String text, String vector) {
    sql.append(TEXT_MATCH);
    if (vector != null) {
      sql.append(SEMANTIC_MATCH);
      params.put("qvec", vector);
      params.put("minSim", SEMANTIC_MIN_SIM);
      params.put("vecWeight", SEMANTIC_WEIGHT);
    }
    sql.append(")");
    params.put("q", text);
    params.put("like", "%" + SearchText.escapeLike(text) + "%");
    params.put("koLike", "%" + SearchText.escapeLike(SearchTermMap.toKorean(text)) + "%");
  }

  private static void addAttributes(StringBuilder sql, Map<String, Object> params, ProductQuery q) {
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
      params.put("freeShipMin", q.freeShipMinKrw());
    }
  }

  /**
   * Per-row sort value. RELEVANCE without a text query degrades to a constant (service avoids it).
   */
  static String sortValue(ProductQuery q) {
    return sortValue(q, null);
  }

  static String sortValue(ProductQuery q, String vector) {
    return sortValue(q, vector, false);
  }

  static String sortValue(ProductQuery q, String vector, boolean salesCount) {
    return switch (q.sort()) {
      case NEWEST -> "p.created_at";
      case PRICE_ASC, PRICE_DESC -> "p.price_krw";
      case POPULAR -> salesCount ? POPULAR_SALES_EXPR : POPULAR_EXPR;
      case REVIEWS -> REVIEWS_EXPR;
      case RELEVANCE -> relevance(q, vector);
    };
  }

  private static String relevance(ProductQuery q, String vector) {
    if (q.text() == null) {
      return "0";
    }
    return vector == null ? RELEVANCE_EXPR : SEMANTIC_RELEVANCE_EXPR;
  }

  static JdbcClient.StatementSpec bind(JdbcClient.StatementSpec spec, Map<String, Object> params) {
    var s = spec;
    for (Map.Entry<String, Object> e : params.entrySet()) {
      s = s.param(e.getKey(), e.getValue());
    }
    return s;
  }
}
