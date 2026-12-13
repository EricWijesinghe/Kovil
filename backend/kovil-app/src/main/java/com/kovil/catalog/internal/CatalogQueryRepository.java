package com.kovil.catalog.internal;

import com.kovil.catalog.api.CatalogDtos;
import com.kovil.catalog.api.CatalogDtos.ProductSummary;
import com.kovil.catalog.api.CatalogDtos.ShippingOptions;
import java.math.BigDecimal;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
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
          + " (SELECT i.url FROM product_images i WHERE i.product_id = p.id ORDER BY i.sort, i.id LIMIT 1) AS thumb,"
          + " EXISTS (SELECT 1 FROM product_best_seller b WHERE b.product_id = p.id) AS is_best";

  private final JdbcClient jdbc;
  private final boolean salesCount;

  @Autowired
  CatalogQueryRepository(
      JdbcClient jdbc, @Value("${kovil.scale.sales-count.enabled:false}") boolean salesCount) {
    this.jdbc = jdbc;
    this.salesCount = salesCount;
  }

  CatalogQueryRepository(JdbcClient jdbc) {
    this(jdbc, false);
  }

  /** All categories, names resolved for the locale with ko/en fallback, ordered by sort. */
  List<CategoryRow> allCategories(String lang) {
    return jdbc.sql(
            """
            SELECT id, parent_id, public_id, slug, icon, cover_image_key,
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

  /** Public id of a category row, for the seller draft view. */
  Optional<UUID> categoryPublicId(long categoryId) {
    return jdbc.sql("SELECT public_id FROM categories WHERE id = :id")
        .param("id", categoryId)
        .query(UUID.class)
        .optional();
  }

  /** Per-product 발송 기한 and 배송비; nulls mean the store default. */
  ShippingOptions shipping(long productId) {
    return jdbc.sql("SELECT ship_due_days, shipping_fee_krw FROM products WHERE id = :id")
        .param("id", productId)
        .query(
            (rs, n) ->
                new ShippingOptions(
                    rs.getObject("ship_due_days", Integer.class),
                    rs.getObject("shipping_fee_krw", Long.class)))
        .optional()
        .orElse(ShippingOptions.STORE_DEFAULT);
  }

  Optional<String> categoryName(long categoryId, String lang) {
    return jdbc.sql(
            "SELECT coalesce(names ->> :lang, names ->> 'en', names ->> 'ko', slug) FROM categories WHERE id = :id")
        .param("lang", lang)
        .param("id", categoryId)
        .query(String.class)
        .optional();
  }

  /** Names from the root down to the category itself, same ko/en fallback as the tree. */
  List<String> categoryPath(long categoryId, String lang) {
    return jdbc.sql(
            """
            WITH RECURSIVE path AS (
                SELECT id, parent_id, names, slug, 0 AS depth FROM categories WHERE id = :id
                UNION ALL
                SELECT c.id, c.parent_id, c.names, c.slug, p.depth + 1
                FROM categories c JOIN path p ON c.id = p.parent_id
            )
            SELECT coalesce(names ->> :lang, names ->> 'en', names ->> 'ko', slug) AS name
            FROM path ORDER BY depth DESC
            """)
        .param("id", categoryId)
        .param("lang", lang)
        .query(String.class)
        .list();
  }

  /** LIVE products: filtered, sorted by a per-row sort value, keyset on (sort value, id). */
  /**
   * Distinct English title words of live products, for typo fixes beyond the term table. shortcut:
   * an arbitrary LIMIT subset, no frequency order, upgrade to a materialized word list at scale.
   */
  List<String> liveTitleWords(int limit) {
    return jdbc.sql(
            """
            SELECT DISTINCT w
            FROM products p,
                 LATERAL regexp_split_to_table(lower(coalesce(p.title, '')), '[^a-z]+') AS w
            WHERE p.status = 'LIVE' AND length(w) >= :minLength
            LIMIT :limit
            """)
        .param("minLength", SearchTypoCorrector.MIN_WORD_LENGTH)
        .param("limit", limit)
        .query(String.class)
        .list();
  }

  List<SummaryRow> listLive(ProductQuery q, CatalogCursor cursor, int limit) {
    return listLive(q, cursor, limit, null);
  }

  /** vector: pgvector literal for hybrid ranking, or null for FTS only. */
  List<SummaryRow> listLive(ProductQuery q, CatalogCursor cursor, int limit, String vector) {
    ProductSearchSql.Filter filter = ProductSearchSql.filter(q, vector);
    String dir = q.sort().direction();
    StringBuilder sql =
        new StringBuilder("SELECT r.* FROM (SELECT ")
            .append(SUMMARY_COLUMNS)
            .append(", ")
            .append(ProductSearchSql.sortValue(q, vector, salesCount))
            .append(" AS sort_val FROM products p")
            .append(filter.where())
            .append(") r");
    if (cursor != null) {
      sql.append(" WHERE (r.sort_val, r.id) ")
          .append(q.sort().keysetOp())
          .append(" (:sortKey, :cursorId)");
    }
    sql.append(" ORDER BY r.sort_val ").append(dir).append(", r.id ").append(dir);
    sql.append(" LIMIT :limit");
    var spec = jdbc.sql(sql.toString()).param("lang", q.lang()).param("limit", limit);
    spec = ProductSearchSql.bind(spec, filter.params());
    if (cursor != null) {
      spec =
          spec.param("sortKey", sortKeyValue(q.sort(), cursor.sortKey()))
              .param("cursorId", cursor.id());
    }
    return spec.query((rs, n) -> mapSummary(rs, q.sort())).list();
  }

  Optional<DetailCore> detailCore(UUID publicId, String lang) {
    return jdbc.sql(
            """
            SELECT p.id, p.seller_id, coalesce(p.translations #>> ARRAY[:lang,'title'], p.title) AS title,
              coalesce(p.translations #>> ARRAY[:lang,'description'], p.description) AS description,
              p.title AS original_title, p.description AS original_description,
              (p.translations #>> ARRAY[:lang,'title'] IS NOT NULL
                OR p.translations #>> ARRAY[:lang,'description'] IS NOT NULL
                OR p.translations #>> ARRAY[:lang,'ingredients'] IS NOT NULL) AS text_translated,
              p.brand, p.price_krw, p.compare_at_krw, p.fit, p.origin_country, p.created_at,
              coalesce(c.names ->> :lang, c.names ->> 'en', c.names ->> 'ko', c.slug) AS category,
              EXISTS (SELECT 1 FROM product_best_seller b WHERE b.product_id = p.id) AS is_best,
              EXISTS (WITH RECURSIVE anc AS (
                        SELECT id, parent_id, slug FROM categories WHERE id = p.category_id
                        UNION ALL
                        SELECT a.id, a.parent_id, a.slug FROM categories a JOIN anc ON a.id = anc.parent_id)
                      SELECT 1 FROM anc WHERE slug = 'beauty') AS is_cosmetics,
              coalesce(p.translations #>> ARRAY[:lang,'ingredients'], p.attrs ->> 'ingredients') AS ingredients,
              p.attrs ->> 'ingredients' AS original_ingredients,
              p.attrs ->> 'expiry_period' AS expiry_period,
              p.attrs ->> 'manufacturer' AS manufacturer,
              (WITH RECURSIVE anc AS (
                        SELECT id, parent_id, slug FROM categories WHERE id = p.category_id
                        UNION ALL
                        SELECT a.id, a.parent_id, a.slug FROM categories a JOIN anc ON a.id = anc.parent_id)
                      SELECT array_agg(slug) FROM anc) AS category_slugs
            FROM products p JOIN categories c ON c.id = p.category_id
            WHERE p.public_id = :pid AND p.status = 'LIVE'
            """)
        .param("lang", lang)
        .param("pid", publicId)
        .query((rs, n) -> mapDetail(rs))
        .optional();
  }

  private static Object sortKeyValue(ProductSort sort, String raw) {
    try {
      return switch (sort) {
        case NEWEST -> Timestamp.from(Instant.parse(raw));
        case RELEVANCE -> new BigDecimal(raw);
        default -> Long.parseLong(raw);
      };
    } catch (RuntimeException ex) {
      throw CatalogErrors.invalid("cursor");
    }
  }

  static ProductSummary toSummary(SummaryRow r) {
    return new ProductSummary(
        r.publicId(),
        r.title(),
        r.brand(),
        r.priceKrw(),
        r.compareAtKrw(),
        r.thumbnailUrl(),
        isNew(r.createdAt()),
        r.best());
  }

  /** NEW badge: listed within the last NEW_WINDOW_DAYS. */
  static boolean isNew(Instant createdAt) {
    return createdAt.isAfter(Instant.now().minus(NEW_WINDOW_DAYS, ChronoUnit.DAYS));
  }

  static final int NEW_WINDOW_DAYS = 30;

  private static SummaryRow mapSummary(ResultSet rs, ProductSort sort) throws SQLException {
    Long compare = rs.getObject("compare_at_krw", Long.class);
    return new SummaryRow(
        rs.getLong("id"),
        rs.getObject("public_id", UUID.class),
        rs.getString("title"),
        rs.getString("brand"),
        rs.getLong("price_krw"),
        compare,
        rs.getString("thumb"),
        rs.getTimestamp("created_at").toInstant(),
        rs.getBoolean("is_best"),
        sortKeyOf(sort, rs));
  }

  /** Cursor key as text: ISO instant for NEWEST, exact decimal for RELEVANCE, integer otherwise. */
  private static String sortKeyOf(ProductSort sort, ResultSet rs) throws SQLException {
    return switch (sort) {
      case NEWEST -> rs.getTimestamp("created_at").toInstant().toString();
      case RELEVANCE -> rs.getBigDecimal("sort_val").toPlainString();
      default -> Long.toString(rs.getLong("sort_val"));
    };
  }

  private static CategoryRow mapCategory(ResultSet rs) throws SQLException {
    long parent = rs.getLong("parent_id");
    return new CategoryRow(
        rs.getLong("id"),
        rs.wasNull() ? null : parent,
        rs.getObject("public_id", UUID.class),
        rs.getString("slug"),
        rs.getString("name"),
        rs.getString("icon"),
        rs.getString("cover_image_key"));
  }

  /** Original image URL per position, with the translated image for the locale when one exists. */
  List<ImageView> detailImages(long productId, String lang) {
    return jdbc.sql(
            """
            SELECT i.url, t.translated_url
            FROM product_images i
            LEFT JOIN product_image_translation t
              ON t.image_id = i.id AND t.lang = :lang AND t.status = 'TRANSLATED'
            WHERE i.product_id = :id ORDER BY i.sort, i.id
            """)
        .param("id", productId)
        .param("lang", lang)
        .query((rs, n) -> new ImageView(rs.getString("url"), rs.getString("translated_url")))
        .list();
  }

  record ImageView(String url, String translatedUrl) {}

  private static DetailCore mapDetail(ResultSet rs) throws SQLException {
    Long compare = rs.getObject("compare_at_krw", Long.class);
    return new DetailCore(
        rs.getLong("id"),
        rs.getLong("seller_id"),
        rs.getString("title"),
        rs.getString("description"),
        rs.getString("original_title"),
        rs.getString("original_description"),
        rs.getBoolean("text_translated"),
        rs.getString("brand"),
        rs.getString("category"),
        rs.getLong("price_krw"),
        compare,
        rs.getString("fit"),
        rs.getString("origin_country"),
        rs.getTimestamp("created_at").toInstant(),
        rs.getBoolean("is_best"),
        cosmetics(rs),
        sizeKind(rs));
  }

  private static SizeConversion.SizeKind sizeKind(ResultSet rs) throws SQLException {
    java.sql.Array slugs = rs.getArray("category_slugs");
    return slugs == null
        ? SizeConversion.SizeKind.TOPS
        : SizeConversion.SizeKind.fromSlugs(List.of((String[]) slugs.getArray()));
  }

  /** Size table for a category, through its parents (pants under bottoms use the bottoms table). */
  SizeConversion.SizeKind sizeKind(long categoryId) {
    List<String> slugs =
        jdbc.sql(
                """
                WITH RECURSIVE anc AS (
                    SELECT id, parent_id, slug FROM categories WHERE id = :id
                    UNION ALL
                    SELECT a.id, a.parent_id, a.slug FROM categories a JOIN anc ON a.id = anc.parent_id)
                SELECT slug FROM anc
                """)
            .param("id", categoryId)
            .query(String.class)
            .list();
    return SizeConversion.SizeKind.fromSlugs(slugs);
  }

  /** Cosmetics block only for beauty-tree products that carry the labelling attributes. */
  private static CatalogDtos.Cosmetics cosmetics(ResultSet rs) throws SQLException {
    if (!rs.getBoolean("is_cosmetics") || rs.getString("original_ingredients") == null) {
      return null;
    }
    return new CatalogDtos.Cosmetics(
        rs.getString("ingredients"),
        rs.getString("original_ingredients"),
        rs.getString("expiry_period"),
        rs.getString("manufacturer"));
  }

  record SummaryRow(
      long id,
      UUID publicId,
      String title,
      String brand,
      long priceKrw,
      Long compareAtKrw,
      String thumbnailUrl,
      Instant createdAt,
      boolean best,
      String sortKey) {}

  record CategoryRow(
      long id,
      Long parentId,
      UUID publicId,
      String slug,
      String name,
      String icon,
      String coverImageKey) {}

  record DetailCore(
      long id,
      long sellerUserId,
      String title,
      String description,
      String originalTitle,
      String originalDescription,
      boolean textTranslated,
      String brand,
      String category,
      long priceKrw,
      Long compareAtKrw,
      String fit,
      String originCountry,
      Instant createdAt,
      boolean best,
      CatalogDtos.Cosmetics cosmetics,
      SizeConversion.SizeKind sizeKind) {}
}
