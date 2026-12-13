package com.kovil.catalog.internal;

import com.kovil.catalog.api.CatalogDtos.DiscountSummary;
import com.kovil.catalog.api.CatalogDtos.SizeRow;
import com.kovil.catalog.api.CatalogDtos.Variant;
import com.kovil.catalog.api.CatalogDtos.VariantDraft;
import com.kovil.shared.id.Ids;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

/** Product core, variants, size chart and images. Parameterized JdbcClient only. */
@Repository
class ProductRepository {

  static final String ROW_COLUMNS =
      "p.id, p.public_id, p.seller_id, p.category_id, p.status, p.title, p.description, p.brand,"
          + " p.fit, p.origin_country, p.price_krw, p.compare_at_krw, p.version, p.review_note,"
          + " p.source_locale, p.submitted_at, p.updated_at, p.takedown_reason,"
          + " p.created_at, p.taken_down_at";

  private final JdbcClient jdbc;

  ProductRepository(JdbcClient jdbc) {
    this.jdbc = jdbc;
  }

  long insert(UUID publicId, long sellerUserId, long categoryId, ProductRowInput in) {
    return jdbc.sql(
            """
            INSERT INTO products (public_id, seller_id, category_id, status, title, description, brand,
              fit, origin_country, price_krw, compare_at_krw, source_locale)
            VALUES (:pid, :seller, :cat, 'DRAFT', :title, :description, :brand, :fit, :origin,
              :price, :compare, 'ko')
            RETURNING id
            """)
        .param("pid", publicId)
        .param("seller", sellerUserId)
        .param("cat", categoryId)
        .param("title", in.title())
        .param("description", in.description())
        .param("brand", in.brand())
        .param("fit", in.fit())
        .param("origin", in.origin())
        .param("price", in.price())
        .param("compare", in.compare())
        .query(Long.class)
        .single();
  }

  void updateFields(long id, ProductRowInput in, long categoryId) {
    jdbc.sql(
            """
            UPDATE products SET title = :title, description = :description, brand = :brand,
              fit = :fit, origin_country = :origin, price_krw = :price, compare_at_krw = :compare,
              category_id = :cat, version = version + 1, updated_at = now()
            WHERE id = :id
            """)
        .param("id", id)
        .param("cat", categoryId)
        .param("title", in.title())
        .param("description", in.description())
        .param("brand", in.brand())
        .param("fit", in.fit())
        .param("origin", in.origin())
        .param("price", in.price())
        .param("compare", in.compare())
        .update();
  }

  /** Moves status and bumps the version. Review fields are set only when a reviewer acts. */
  void setStatus(long id, ProductStatus to, String reviewNote, Long reviewerId) {
    jdbc.sql(
            """
            UPDATE products SET status = :status, review_note = CAST(:note AS TEXT),
              submitted_at = CASE WHEN CAST(:status AS TEXT) = 'PENDING_REVIEW' THEN now() ELSE submitted_at END,
              reviewed_by = COALESCE(CAST(:reviewer AS BIGINT), reviewed_by),
              reviewed_at = CASE WHEN CAST(:reviewer AS BIGINT) IS NOT NULL THEN now() ELSE reviewed_at END,
              version = version + 1, updated_at = now()
            WHERE id = :id
            """)
        .param("id", id)
        .param("status", to.name())
        .param("note", reviewNote)
        .param("reviewer", reviewerId)
        .update();
  }

  /**
   * Takedown writes status, the coded reason, the memo (review_note) and the takedown time
   * together.
   */
  void setTakedown(long id, String reasonCode, String memo, long reviewerId) {
    jdbc.sql(
            """
            UPDATE products SET status = 'TAKEN_DOWN', takedown_reason = :reason,
              review_note = CAST(:memo AS TEXT), taken_down_at = now(),
              reviewed_by = :reviewer, reviewed_at = now(),
              version = version + 1, updated_at = now()
            WHERE id = :id
            """)
        .param("id", id)
        .param("reason", reasonCode)
        .param("memo", memo)
        .param("reviewer", reviewerId)
        .update();
  }

  /** The scheduled or active period discount on this product, if any. */
  Optional<DiscountSummary> openDiscount(UUID publicId) {
    return jdbc.sql(
            """
            SELECT percent, ends_at FROM seller_period_discount
            WHERE product_public_id = :id AND status IN ('SCHEDULED', 'ACTIVE')
            ORDER BY starts_at LIMIT 1
            """)
        .param("id", publicId)
        .query(
            (rs, n) ->
                new DiscountSummary(rs.getInt("percent"), rs.getTimestamp("ends_at").toInstant()))
        .optional();
  }

  /**
   * Seller orders still open for this product (paid, preparing, shipped or awaiting confirmation).
   */
  long openSellerOrderCount(long productId) {
    return jdbc.sql(
            """
            SELECT COUNT(DISTINCT so.id) FROM order_lines ol
              JOIN seller_orders so ON so.id = ol.seller_order_id
              JOIN product_variant v ON v.id = ol.sku_id
            WHERE v.product_id = :id AND so.status IN ('PAID', 'PREPARING', 'SHIPPED', 'DELIVERED')
            """)
        .param("id", productId)
        .query(Long.class)
        .single();
  }

  void setCategory(long id, long categoryId) {
    jdbc.sql("UPDATE products SET category_id = :cat, updated_at = now() WHERE id = :id")
        .param("id", id)
        .param("cat", categoryId)
        .update();
  }

  void updatePrice(long id, long priceKrw, Long compareAtKrw) {
    jdbc.sql(
            "UPDATE products SET price_krw = :price, compare_at_krw = :compare,"
                + " version = version + 1, updated_at = now() WHERE id = :id")
        .param("id", id)
        .param("price", priceKrw)
        .param("compare", compareAtKrw, java.sql.Types.BIGINT)
        .update();
  }

  void delete(long id) {
    jdbc.sql("DELETE FROM products WHERE id = :id").param("id", id).update();
  }

  Optional<ProductRow> findByPublicId(UUID publicId, boolean lock) {
    String suffix = lock ? " FOR UPDATE" : "";
    return jdbc.sql("SELECT " + ROW_COLUMNS + " FROM products p WHERE p.public_id = :pid" + suffix)
        .param("pid", publicId)
        .query((rs, n) -> mapRow(rs))
        .optional();
  }

  /** {@code status} null returns every status; otherwise only rows in that status. */
  List<ProductRow> pageBySeller(long sellerUserId, ProductStatus status, long afterId, int limit) {
    String statusFilter = status == null ? "" : " AND p.status = :status";
    JdbcClient.StatementSpec stmt =
        jdbc.sql(
                "SELECT "
                    + ROW_COLUMNS
                    + " FROM products p WHERE p.seller_id = :seller AND p.id > :after"
                    + statusFilter
                    + " ORDER BY p.id LIMIT :limit")
            .param("seller", sellerUserId)
            .param("after", afterId)
            .param("limit", limit);
    if (status != null) {
      stmt = stmt.param("status", status.name());
    }
    return stmt.query((rs, n) -> mapRow(rs)).list();
  }

  /** Product count per status for the seller's list tabs; statuses with no rows are absent. */
  Map<ProductStatus, Long> countBySellerStatus(long sellerUserId) {
    return jdbc.sql(
            "SELECT p.status, COUNT(*) AS n FROM products p WHERE p.seller_id = :seller GROUP BY p.status")
        .param("seller", sellerUserId)
        .query(
            rs -> {
              Map<ProductStatus, Long> counts = new EnumMap<>(ProductStatus.class);
              while (rs.next()) {
                counts.put(ProductStatus.valueOf(rs.getString("status")), rs.getLong("n"));
              }
              return counts;
            });
  }

  Optional<ProductRow> findOwned(UUID publicId, long sellerUserId) {
    return findByPublicId(publicId, false).filter(r -> r.sellerUserId() == sellerUserId);
  }

  Optional<Long> variantId(long productId, UUID variantPublicId) {
    return jdbc.sql("SELECT id FROM product_variant WHERE product_id = :id AND public_id = :pid")
        .param("id", productId)
        .param("pid", variantPublicId)
        .query(Long.class)
        .optional();
  }

  boolean isPriceLocked(long productId) {
    return jdbc.sql("SELECT price_locked FROM products WHERE id = :id")
        .param("id", productId)
        .query(Boolean.class)
        .single();
  }

  void setPriceLocked(UUID publicId, boolean locked) {
    int rows =
        jdbc.sql("UPDATE products SET price_locked = :locked WHERE public_id = :pid")
            .param("locked", locked)
            .param("pid", publicId)
            .update();
    if (rows != 1) {
      throw new IllegalStateException("no product for public id " + publicId);
    }
  }

  void setVariantStock(long variantId, int stock) {
    jdbc.sql("UPDATE product_variant SET stock = :stock WHERE id = :id")
        .param("id", variantId)
        .param("stock", stock)
        .update();
  }

  void replaceVariants(long productId, List<VariantDraft> variants) {
    jdbc.sql("DELETE FROM product_variant WHERE product_id = :id").param("id", productId).update();
    for (VariantDraft v : variants) {
      jdbc.sql(
              "INSERT INTO product_variant (public_id, product_id, size, color, stock)"
                  + " VALUES (:pid, :id, :size, :color, :stock)")
          .param("pid", Ids.newUuidV7())
          .param("id", productId)
          .param("size", v.size())
          .param("color", v.color())
          .param("stock", v.stock())
          .update();
    }
  }

  void updateColor(long productId, String code, String name) {
    jdbc.sql("UPDATE products SET color_code = :code, color_name = :name WHERE id = :id")
        .param("id", productId)
        .param("code", code)
        .param("name", name)
        .update();
  }

  void replaceSizeChart(long productId, List<SizeRow> chart) {
    jdbc.sql("DELETE FROM size_chart WHERE product_id = :id").param("id", productId).update();
    int sort = 0;
    for (SizeRow row : chart) {
      jdbc.sql(
              "INSERT INTO size_chart (product_id, size, chest_cm, waist_cm, length_cm, shoulder_cm,"
                  + " sleeve_cm, sort) VALUES (:id, :size, :chest, :waist, :length, :shoulder,"
                  + " :sleeve, :sort)")
          .param("id", productId)
          .param("size", row.size())
          .param("chest", row.chestCm())
          .param("waist", row.waistCm())
          .param("length", row.lengthCm())
          .param("shoulder", row.shoulderCm())
          .param("sleeve", row.sleeveCm())
          .param("sort", sort++)
          .update();
    }
  }

  void replaceImages(long productId, List<String> urls) {
    jdbc.sql("DELETE FROM product_images WHERE product_id = :id").param("id", productId).update();
    int sort = 0;
    for (String url : urls) {
      jdbc.sql("INSERT INTO product_images (product_id, url, sort) VALUES (:id, :url, :sort)")
          .param("id", productId)
          .param("url", url)
          .param("sort", sort++)
          .update();
    }
  }

  List<Variant> variants(long productId) {
    return jdbc.sql(
            "SELECT public_id, size, color, stock FROM product_variant WHERE product_id = :id ORDER"
                + " BY size, color")
        .param("id", productId)
        .query(
            (rs, n) ->
                new Variant(
                    rs.getObject("public_id", UUID.class),
                    rs.getString("size"),
                    rs.getString("color"),
                    ColorStandard.codeOf(rs.getString("color")),
                    rs.getInt("stock")))
        .list();
  }

  List<SizeRow> sizeChart(long productId) {
    return jdbc.sql(
            "SELECT size, chest_cm, waist_cm, length_cm, shoulder_cm, sleeve_cm FROM size_chart"
                + " WHERE product_id = :id"
                + " ORDER BY sort")
        .param("id", productId)
        .query(
            (rs, n) ->
                new SizeRow(
                    rs.getString("size"),
                    rs.getBigDecimal("chest_cm"),
                    rs.getBigDecimal("waist_cm"),
                    rs.getBigDecimal("length_cm"),
                    rs.getBigDecimal("shoulder_cm"),
                    rs.getBigDecimal("sleeve_cm")))
        .list();
  }

  List<String> images(long productId) {
    return jdbc.sql("SELECT url FROM product_images WHERE product_id = :id ORDER BY sort, id")
        .param("id", productId)
        .query(String.class)
        .list();
  }

  /**
   * Review queue, oldest submission first, keyset on (submitted_at, id). Without a day window it
   * lists PENDING_REVIEW only. With [from, to): "registered" lists products submitted in the window
   * (including ones auto-published that day); "edited" lists live products edited in the window
   * that were submitted earlier. Both keep the staff take-down path reachable.
   */
  /** Count of the same day window the review list reads, so tab counts and rows agree. */
  long countReviewWindow(Instant from, Instant to, boolean edited) {
    return jdbc.sql("SELECT count(*) FROM products p WHERE " + windowStatus(from, edited))
        .param("from", Timestamp.from(from))
        .param("to", Timestamp.from(to))
        .query(Long.class)
        .single();
  }

  /** Products with at least one open product report (trust_report, PRODUCT subject). */
  long countOpenProductReports() {
    return jdbc.sql(
            "SELECT count(DISTINCT product_id) FROM trust_report"
                + " WHERE subject_type = 'PRODUCT' AND status = 'OPEN'")
        .query(Long.class)
        .single();
  }

  /** WHERE predicate for the review list and its counts. */
  static String windowStatus(Instant from, boolean edited) {
    return from == null
        ? "p.status = 'PENDING_REVIEW'"
        : edited
            ? "p.status IN ('LIVE', 'PAUSED') AND p.updated_at >= :from AND p.updated_at < :to"
                + " AND p.submitted_at < :from"
            : "p.status IN ('PENDING_REVIEW', 'LIVE', 'PAUSED')"
                + " AND p.submitted_at >= :from AND p.submitted_at < :to";
  }

  List<ProductRow> pageReview(
      CatalogCursor cursor,
      int limit,
      Instant from,
      Instant to,
      boolean edited,
      ReviewFilter filter) {
    String status = windowStatus(from, edited);
    String where = cursor == null ? "" : " AND (p.submitted_at, p.id) > (:ts, :id)";
    if (filter.sellerUserId() != null) {
      where += " AND p.seller_id = :sellerFilter";
    }
    if (filter.categorySlug() != null) {
      where +=
          " AND p.category_id IN (WITH RECURSIVE sub AS (SELECT id FROM categories WHERE slug ="
              + " :categoryFilter UNION ALL SELECT c.id FROM categories c JOIN sub ON c.parent_id ="
              + " sub.id) SELECT id FROM sub)";
    }
    var spec =
        jdbc.sql(
                "SELECT "
                    + ROW_COLUMNS
                    + " FROM products p WHERE "
                    + status
                    + where
                    + " ORDER BY p.submitted_at, p.id LIMIT :limit")
            .param("limit", limit);
    if (from != null) {
      spec = spec.param("from", Timestamp.from(from)).param("to", Timestamp.from(to));
    }
    if (cursor != null) {
      spec =
          spec.param("ts", Timestamp.from(Instant.parse(cursor.sortKey())))
              .param("id", cursor.id());
    }
    if (filter.sellerUserId() != null) {
      spec = spec.param("sellerFilter", filter.sellerUserId());
    }
    if (filter.categorySlug() != null) {
      spec = spec.param("categoryFilter", filter.categorySlug());
    }
    return spec.query((rs, n) -> mapRow(rs)).list();
  }

  /** Effective translated title (seller edit, else machine text) for one language, if any. */
  Optional<String> translatedTitle(long productId, String lang) {
    return jdbc.sql(
            "SELECT p.translations #>> ARRAY[:lang, 'title'] FROM products p WHERE p.id = :id")
        .param("lang", lang)
        .param("id", productId)
        .query(String.class)
        .optional()
        .filter(t -> !t.isBlank());
  }

  /** Maps a row from ROW_COLUMNS. */
  static ProductRow mapRow(ResultSet rs) throws SQLException {
    Long compare = rs.getObject("compare_at_krw", Long.class);
    return new ProductRow(
        rs.getLong("id"),
        rs.getObject("public_id", UUID.class),
        rs.getLong("seller_id"),
        rs.getLong("category_id"),
        ProductStatus.valueOf(rs.getString("status")),
        rs.getString("title"),
        rs.getString("description"),
        rs.getString("brand"),
        rs.getString("fit"),
        rs.getString("origin_country"),
        rs.getLong("price_krw"),
        compare,
        rs.getLong("version"),
        rs.getString("review_note"),
        rs.getString("source_locale"),
        instantOrNull(rs.getTimestamp("submitted_at")),
        rs.getTimestamp("updated_at").toInstant(),
        rs.getString("takedown_reason"),
        rs.getTimestamp("created_at").toInstant(),
        instantOrNull(rs.getTimestamp("taken_down_at")));
  }

  private static java.time.Instant instantOrNull(Timestamp ts) {
    return ts == null ? null : ts.toInstant();
  }

  /** Write-side inputs, already validated. */
  record ProductRowInput(
      String title,
      String description,
      String brand,
      String fit,
      String origin,
      long price,
      Long compare) {}
}
