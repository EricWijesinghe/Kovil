package com.kovil.recs.internal;

import com.kovil.recs.api.RecsDtos.RelatedItem;
import com.kovil.recs.internal.RelatedRanker.Pair;
import com.kovil.recs.internal.RelatedRanker.Pick;
import com.kovil.recs.internal.RelatedRanker.Product;
import com.kovil.trust.api.ExposureBlock;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

/** SQL for the nightly rebuild inputs and output, and related reads. */
@Repository
class RecsRepository {

  private static final String ITEM_COLUMNS =
      "p.public_id, coalesce(p.translations #>> ARRAY[:lang,'title'], p.title) AS title,"
          + " p.price_krw, (SELECT i.url FROM product_images i WHERE i.product_id = p.id"
          + " ORDER BY i.sort, i.id LIMIT 1) AS thumb";

  private final JdbcClient jdbc;

  RecsRepository(JdbcClient jdbc) {
    this.jdbc = jdbc;
  }

  Optional<Long> liveProductId(UUID publicId) {
    return jdbc.sql("SELECT id FROM products WHERE public_id = :pid AND status = 'LIVE'")
        .param("pid", publicId)
        .query(Long.class)
        .optional();
  }

  /** Co-view: distinct product pairs seen by the same anonymous visitor in the window. */
  List<Pair> coViewPairs(Instant since) {
    return jdbc.sql(
            """
            WITH v AS (
              SELECT DISTINCT product_id, anon_id FROM analytics_event
              WHERE event_type = 'PRODUCT_VIEW' AND source = 'CLIENT' AND anon_id IS NOT NULL
                AND product_id IS NOT NULL AND occurred_at >= :since)
            SELECT a.product_id, b.product_id AS related, count(*) AS w
            FROM v a JOIN v b ON a.anon_id = b.anon_id AND a.product_id <> b.product_id
            GROUP BY a.product_id, b.product_id
            """)
        .param("since", Timestamp.from(since))
        .query((rs, n) -> new Pair(rs.getLong(1), rs.getLong(2), rs.getLong(3)))
        .list();
  }

  /** Co-purchase: distinct orders containing both products, via variant SKUs. */
  List<Pair> coPurchasePairs(Instant since) {
    return jdbc.sql(
            """
            WITH l AS (
              SELECT DISTINCT o.id AS order_id, v.product_id
              FROM order_lines ol
              JOIN orders o ON o.id = ol.order_id
              JOIN product_variant v ON v.id = ol.sku_id
              WHERE o.paid_at >= :since AND o.status NOT IN ('PENDING_PAYMENT','CANCELLED','REFUNDED')
            )
            SELECT a.product_id, b.product_id AS related, count(*) AS w
            FROM l a JOIN l b ON a.order_id = b.order_id AND a.product_id <> b.product_id
            GROUP BY a.product_id, b.product_id
            """)
        .param("since", Timestamp.from(since))
        .query((rs, n) -> new Pair(rs.getLong(1), rs.getLong(2), rs.getLong(3)))
        .list();
  }

  List<Product> liveProducts(Instant since) {
    return jdbc.sql(
            """
            SELECT p.id, p.category_id,
              (SELECT coalesce(sum(ol.qty), 0) FROM order_lines ol
                 JOIN orders o ON o.id = ol.order_id
                 JOIN product_variant v ON v.id = ol.sku_id
               WHERE v.product_id = p.id AND o.paid_at >= :since AND o.status NOT IN ('PENDING_PAYMENT','CANCELLED','REFUNDED')
              ) AS sold
            FROM products p WHERE p.status = 'LIVE'
            """)
        .param("since", Timestamp.from(since))
        .query((rs, n) -> new Product(rs.getLong(1), rs.getLong(2), rs.getLong(3)))
        .list();
  }

  void clearRelated() {
    jdbc.sql("DELETE FROM product_related").update();
  }

  void replaceRelated(long productId, List<Pick> picks) {
    for (int i = 0; i < picks.size(); i++) {
      Pick pick = picks.get(i);
      jdbc.sql(
              """
              INSERT INTO product_related (product_id, rank, related_product_id, source, score)
              VALUES (:p, :rank, :r, :src, :score)
              """)
          .param("p", productId)
          .param("rank", i + 1)
          .param("r", pick.relatedId())
          .param("src", pick.source())
          .param("score", pick.score())
          .update();
    }
  }

  static final String STORED_RELATED_SQL =
      "SELECT "
          + ITEM_COLUMNS
          + ", r.source FROM product_related r"
          + " JOIN products p ON p.id = r.related_product_id"
          + " WHERE r.product_id = :pid AND p.status = 'LIVE' AND "
          + ExposureBlock.sellerNotBlocked("p")
          + " ORDER BY r.rank LIMIT :limit";

  List<RelatedItem> storedRelated(long productId, String lang, int limit) {
    return jdbc.sql(STORED_RELATED_SQL)
        .param("lang", lang)
        .param("pid", productId)
        .param("limit", limit)
        .query((rs, n) -> item(rs, rs.getString(5)))
        .list();
  }

  static final String CATEGORY_BESTSELLERS_SQL =
      "SELECT "
          + ITEM_COLUMNS
          + " FROM products p"
          + " WHERE p.category_id = (SELECT category_id FROM products WHERE id = :pid)"
          + " AND p.id <> :pid AND p.status = 'LIVE' AND "
          + ExposureBlock.sellerNotBlocked("p")
          + " ORDER BY (SELECT coalesce(sum(ol.qty), 0) FROM order_lines ol"
          + " JOIN product_variant v ON v.id = ol.sku_id WHERE v.product_id = p.id) DESC,"
          + " p.id DESC LIMIT :limit";

  List<RelatedItem> categoryBestsellers(long productId, String lang, int limit) {
    return jdbc.sql(CATEGORY_BESTSELLERS_SQL)
        .param("lang", lang)
        .param("pid", productId)
        .param("limit", limit)
        .query((rs, n) -> item(rs, RelatedRanker.CATEGORY_BESTSELLER))
        .list();
  }

  private static RelatedItem item(ResultSet rs, String source) throws SQLException {
    return new RelatedItem(
        rs.getObject(1, UUID.class), rs.getString(2), rs.getLong(3), rs.getString(4), source);
  }
}
