package com.kovil.catalog.internal;

import com.kovil.catalog.api.CatalogDtos.FacetCount;
import com.kovil.catalog.api.CatalogDtos.Facets;
import java.util.List;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

/** Facet counts over the same filtered LIVE set as the listing (first page only, on request). */
@Repository
class ProductFacets {

  private final JdbcClient jdbc;

  ProductFacets(JdbcClient jdbc) {
    this.jdbc = jdbc;
  }

  Facets of(ProductQuery q) {
    return of(q, null);
  }

  Facets of(ProductQuery q, String vector) {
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
