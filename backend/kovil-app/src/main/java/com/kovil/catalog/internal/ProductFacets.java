package com.kovil.catalog.internal;

import com.kovil.catalog.api.CatalogDtos.FacetCount;
import com.kovil.catalog.api.CatalogDtos.Facets;
import java.util.List;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

/**
 * Facet counts over the same filtered LIVE set as the listing (first page only, on request). With
 * kovil.scale.facet-mv.enabled, category-scope-only queries read product_facet_counts instead.
 */
@Repository
class ProductFacets {

  private final JdbcClient jdbc;
  private final boolean useView;

  ProductFacets(JdbcClient jdbc, @Value("${kovil.scale.facet-mv.enabled:false}") boolean useView) {
    this.jdbc = jdbc;
    this.useView = useView;
  }

  Facets of(ProductQuery q) {
    return of(q, null);
  }

  Facets of(ProductQuery q, String vector) {
    if (useView && vector == null && ProductSearchSql.isCategoryScopeOnly(q)) {
      return ofView(q);
    }
    ProductSearchSql.Filter f = ProductSearchSql.filter(q, vector);
    return new Facets(
        counts(
            "SELECT v.size AS value, count(DISTINCT p.id) AS n FROM products p"
                + " JOIN product_variant v ON v.product_id = p.id",
            f,
            "v.size"),
        counts(
            "SELECT v.color AS value, count(DISTINCT p.id) AS n FROM products p"
                + " JOIN product_variant v ON v.product_id = p.id",
            f,
            "v.color"),
        counts("SELECT p.fit AS value, count(*) AS n FROM products p", f, "p.fit"),
        counts(
            "SELECT c.slug AS value, count(*) AS n FROM products p"
                + " JOIN categories c ON c.id = p.category_id",
            f,
            "c.slug"));
  }

  private Facets ofView(ProductQuery q) {
    String scope =
        q.categoryId() == null
            ? ""
            : " AND category_id IN (" + ProductSearchSql.SUBTREE + ")";
    return new Facets(
        viewCounts("SIZE", q, scope),
        viewCounts("COLOR", q, scope),
        viewCounts("FIT", q, scope),
        viewCounts("CATEGORY", q, scope));
  }

  /** Sums the per-category rows; kind is a fixed literal, scope is built from fixed fragments. */
  private List<FacetCount> viewCounts(String kind, ProductQuery q, String scope) {
    String sql =
        "SELECT value, sum(n) AS n FROM product_facet_counts WHERE kind = :kind"
            + scope
            + " GROUP BY value ORDER BY n DESC, value";
    var spec = jdbc.sql(sql).param("kind", kind);
    if (q.categoryId() != null) {
      spec = spec.param("catId", q.categoryId());
    }
    return spec.query((rs, n) -> new FacetCount(rs.getString("value"), rs.getLong("n"))).list();
  }

  /**
   * The filter's WHERE is appended after the FROM part; column is a fixed literal, never user
   * input.
   */
  private List<FacetCount> counts(String from, ProductSearchSql.Filter f, String column) {
    String sql = from + f.where() + " GROUP BY " + column + " ORDER BY n DESC, value";
    return ProductSearchSql.bind(jdbc.sql(sql), f.params())
        .query((rs, n) -> new FacetCount(rs.getString("value"), rs.getLong("n")))
        .list();
  }
}
