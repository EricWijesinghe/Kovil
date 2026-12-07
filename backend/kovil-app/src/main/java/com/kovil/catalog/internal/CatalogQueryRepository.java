package com.kovil.catalog.internal;

import com.kovil.catalog.api.CatalogDtos.ProductSummary;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

/**
 * Public catalog reads: category tree, FTS + trigram search, keyset listing, product detail core.
 */
@Repository
class CatalogQueryRepository {

  private static final String SUMMARY_COLUMNS =
      "p.id, p.public_id, coalesce(p.translations #>> ARRAY[:lang,'title'], p.title) AS title, p.brand,"
          + " p.price_krw, p.compare_at_krw, p.created_at,"
          + " (SELECT i.url FROM product_images i WHERE i.product_id = p.id ORDER BY i.sort, i.id LIMIT 1) AS thumb";

  private final JdbcClient jdbc;

  CatalogQueryRepository(JdbcClient jdbc) {
    this.jdbc = jdbc;
  }

  /** All categories, names resolved for the locale with ko/en fallback, ordered by sort. */
  List<CategoryRow> allCategories(String lang) {
    return jdbc.sql(
            """
            SELECT id, parent_id, public_id, slug, icon,
              coalesce(names ->> :lang, names ->> 'en', names ->> 'ko', slug) AS name
            FROM categories ORDER BY sort, id
            """)
        .param("lang", lang)
        .query((rs, n) -> mapCategory(rs))
        .list();
  }

  Optional<Long> categoryIdBySlug(String slug) {
    return jdbc.sql("SELECT id FROM categories WHERE slug = :slug")
        .param("slug", slug)
        .query(Long.class)
        .optional();
  }

  Optional<Long> categoryIdByPublicId(UUID publicId) {
    return jdbc.sql("SELECT id FROM categories WHERE public_id = :pid")
        .param("pid", publicId)
        .query(Long.class)
        .optional();
  }

  Optional<String> categoryName(long categoryId, String lang) {
    return jdbc.sql(
            "SELECT coalesce(names ->> :lang, names ->> 'en', names ->> 'ko', slug) FROM categories WHERE id = :id")
        .param("lang", lang)
        .param("id", categoryId)
        .query(String.class)
        .optional();
  }

  /** Products on the LIVE list. Filters are bound parameters; sort keys come from a fixed enum. */
  List<SummaryRow> listLive(ProductQuery q, CatalogCursor cursor, int limit) {
    StringBuilder sql =
        new StringBuilder("SELECT ")
            .append(SUMMARY_COLUMNS)
            .append(" FROM products p WHERE p.status = 'LIVE'");
    if (q.categoryId() != null) {
      sql.append(" AND p.category_id IN (").append(SUBTREE).append(")");
    }
    if (q.text() != null) {
      sql.append(
          " AND (p.search_doc @@ plainto_tsquery('simple', :q)"
              + " OR p.title % :q OR p.brand % :q)");
    }
    if (q.fit() != null) {
      sql.append(" AND p.fit = :fit");
    }
    if (q.size() != null) {
      sql.append(
          " AND EXISTS (SELECT 1 FROM product_variant v WHERE v.product_id = p.id AND v.size = :size)");
    }
    if (q.minPrice() != null) {
      sql.append(" AND p.price_krw >= :minPrice");
    }
    if (q.maxPrice() != null) {
      sql.append(" AND p.price_krw <= :maxPrice");
    }
    appendKeyset(sql, q.sort(), cursor != null);
    sql.append(" ORDER BY ")
        .append(q.sort().orderBy())
        .append(", p.id ")
        .append(q.sort().direction());
    sql.append(" LIMIT :limit");
    var spec = jdbc.sql(sql.toString()).param("lang", q.lang()).param("limit", limit);
    spec = bindFilters(spec, q, cursor);
    return spec.query((rs, n) -> mapSummary(rs)).list();
  }

  Optional<DetailCore> detailCore(UUID publicId, String lang) {
    return jdbc.sql(
            """
            SELECT p.id, p.seller_id, coalesce(p.translations #>> ARRAY[:lang,'title'], p.title) AS title,
              p.brand, p.price_krw, p.compare_at_krw, p.fit, p.origin_country,
              coalesce(c.names ->> :lang, c.names ->> 'en', c.names ->> 'ko', c.slug) AS category
            FROM products p JOIN categories c ON c.id = p.category_id
            WHERE p.public_id = :pid AND p.status = 'LIVE'
            """)
        .param("lang", lang)
        .param("pid", publicId)
        .query((rs, n) -> mapDetail(rs))
        .optional();
  }

  private static final String SUBTREE =
      "WITH RECURSIVE tree AS (SELECT id FROM categories WHERE id = :catId"
          + " UNION ALL SELECT c.id FROM categories c JOIN tree t ON c.parent_id = t.id) SELECT id FROM tree";

  private static void appendKeyset(StringBuilder sql, ProductSort sort, boolean hasCursor) {
    if (hasCursor) {
      sql.append(" AND (")
          .append(sort.orderBy())
          .append(", p.id) ")
          .append(sort.keysetOp())
          .append(" (:sortKey, :cursorId)");
    }
  }

  private static JdbcClient.StatementSpec bindFilters(
      JdbcClient.StatementSpec spec, ProductQuery q, CatalogCursor cursor) {
    var s = spec;
    if (q.categoryId() != null) {
      s = s.param("catId", q.categoryId());
    }
    if (q.text() != null) {
      s = s.param("q", q.text());
    }
    if (q.fit() != null) {
      s = s.param("fit", q.fit());
    }
    if (q.size() != null) {
      s = s.param("size", q.size());
    }
    if (q.minPrice() != null) {
      s = s.param("minPrice", q.minPrice());
    }
    if (q.maxPrice() != null) {
      s = s.param("maxPrice", q.maxPrice());
    }
    if (cursor != null) {
      s =
          s.param("sortKey", sortKeyValue(q.sort(), cursor.sortKey()))
              .param("cursorId", cursor.id());
    }
    return s;
  }

  private static Object sortKeyValue(ProductSort sort, String raw) {
    try {
      return sort == ProductSort.NEWEST ? Timestamp.from(Instant.parse(raw)) : Long.parseLong(raw);
    } catch (RuntimeException ex) {
      throw CatalogErrors.invalid("cursor");
    }
  }

  /**
   * Cursor key for a row under the active sort: created_at ISO-8601 for NEWEST, price otherwise.
   */
  static String sortKeyOf(ProductSort sort, SummaryRow row) {
    return sort == ProductSort.NEWEST ? row.createdAt().toString() : Long.toString(row.priceKrw());
  }

  static ProductSummary toSummary(SummaryRow r) {
    return new ProductSummary(
        r.publicId(), r.title(), r.brand(), r.priceKrw(), r.compareAtKrw(), r.thumbnailUrl());
  }

  private static SummaryRow mapSummary(ResultSet rs) throws SQLException {
    Long compare = rs.getObject("compare_at_krw", Long.class);
    return new SummaryRow(
        rs.getLong("id"),
        rs.getObject("public_id", UUID.class),
        rs.getString("title"),
        rs.getString("brand"),
        rs.getLong("price_krw"),
        compare,
        rs.getString("thumb"),
        rs.getTimestamp("created_at").toInstant());
  }

  private static CategoryRow mapCategory(ResultSet rs) throws SQLException {
    long parent = rs.getLong("parent_id");
    return new CategoryRow(
        rs.getLong("id"),
        rs.wasNull() ? null : parent,
        rs.getObject("public_id", UUID.class),
        rs.getString("slug"),
        rs.getString("name"),
        rs.getString("icon"));
  }

  private static DetailCore mapDetail(ResultSet rs) throws SQLException {
    Long compare = rs.getObject("compare_at_krw", Long.class);
    return new DetailCore(
        rs.getLong("id"),
        rs.getLong("seller_id"),
        rs.getString("title"),
        rs.getString("brand"),
        rs.getString("category"),
        rs.getLong("price_krw"),
        compare,
        rs.getString("fit"),
        rs.getString("origin_country"));
  }

  record SummaryRow(
      long id,
      UUID publicId,
      String title,
      String brand,
      long priceKrw,
      Long compareAtKrw,
      String thumbnailUrl,
      Instant createdAt) {}

  record CategoryRow(
      long id, Long parentId, UUID publicId, String slug, String name, String icon) {}

  record DetailCore(
      long id,
      long sellerUserId,
      String title,
      String brand,
      String category,
      long priceKrw,
      Long compareAtKrw,
      String fit,
      String originCountry) {}
}
