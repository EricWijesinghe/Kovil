package com.kovil.recs.internal;

import com.kovil.recs.internal.FeedRanker.Candidate;
import com.kovil.trust.api.ExposureBlock;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

/** Feed inputs: live products with 30-day sold quantity, and a member's category affinity. */
@Repository
class FeedRepository {

  /** Display fields of one live product. */
  record FeedRow(
      long id,
      UUID publicId,
      String title,
      String brand,
      long priceKrw,
      Long compareAtKrw,
      String thumbnailUrl,
      boolean isNew) {}

  /**
   * shortcut: candidate pool is the newest 500 live products, upgrade to a materialized view at
   * scale.
   */
  static final int CANDIDATE_LIMIT = 500;

  private final JdbcClient jdbc;

  FeedRepository(JdbcClient jdbc) {
    this.jdbc = jdbc;
  }

  Optional<Long> buyerId(UUID publicId) {
    return jdbc.sql("SELECT id FROM users WHERE public_id = :pid")
        .param("pid", publicId)
        .query(Long.class)
        .optional();
  }

  /** Paid line count per category for one buyer in the window. */
  Map<Long, Long> categoryAffinity(long buyerId, Instant since) {
    return jdbc
        .sql(
            """
            SELECT p.category_id, count(*) AS n
            FROM order_lines ol
            JOIN orders o ON o.id = ol.order_id
            JOIN product_variant v ON v.id = ol.sku_id
            JOIN products p ON p.id = v.product_id
            WHERE o.buyer_id = :buyer AND o.paid_at >= :since
              AND o.status NOT IN ('PENDING_PAYMENT','CANCELLED','REFUNDED')
            GROUP BY p.category_id
            """)
        .param("buyer", buyerId)
        .param("since", Timestamp.from(since))
        .query((rs, n) -> Map.entry(rs.getLong(1), rs.getLong(2)))
        .list()
        .stream()
        .collect(Collectors.toUnmodifiableMap(Map.Entry::getKey, Map.Entry::getValue));
  }

  List<Candidate> candidates(Instant since, Map<Long, Long> affinity, Instant now) {
    return jdbc.sql(
            """
            SELECT p.id, p.public_id, p.seller_id, p.category_id,
              (SELECT coalesce(sum(ol.qty), 0) FROM order_lines ol
                 JOIN orders o ON o.id = ol.order_id
                 JOIN product_variant v ON v.id = ol.sku_id
               WHERE v.product_id = p.id AND o.paid_at >= :since
                 AND o.status NOT IN ('PENDING_PAYMENT','CANCELLED','REFUNDED')) AS sold,
              p.created_at
            FROM products p
            WHERE p.status = 'LIVE' AND %s
            ORDER BY p.created_at DESC, p.id DESC
            LIMIT :limit
            """
                .formatted(ExposureBlock.sellerNotBlocked("p")))
        .param("since", Timestamp.from(since))
        .param("limit", CANDIDATE_LIMIT)
        .query(
            (rs, n) -> {
              long category = rs.getLong("category_id");
              double ageDays =
                  (now.toEpochMilli() - rs.getTimestamp("created_at").getTime()) / 86_400_000.0;
              return new Candidate(
                  rs.getLong("id"),
                  rs.getObject("public_id", UUID.class),
                  rs.getLong("seller_id"),
                  category,
                  rs.getLong("sold"),
                  Math.max(0, ageDays),
                  affinity.getOrDefault(category, 0L));
            })
        .list();
  }

  /** Display rows for one page, in the given id order. Title follows the request locale. */
  List<FeedRow> summaries(List<Long> ids, String lang, Instant newSince) {
    if (ids.isEmpty()) return List.of();
    return jdbc.sql(
            """
            SELECT p.id, p.public_id, coalesce(p.translations #>> ARRAY[:lang,'title'], p.title) AS title,
              p.brand, p.price_krw, p.compare_at_krw, p.created_at >= :newSince AS is_new,
              (SELECT i.url FROM product_images i WHERE i.product_id = p.id
               ORDER BY i.sort, i.id LIMIT 1) AS thumb
            FROM products p WHERE p.id IN (:ids)
            """)
        .param("lang", lang)
        .param("ids", ids)
        .param("newSince", Timestamp.from(newSince))
        .query(
            (rs, n) ->
                new FeedRow(
                    rs.getLong("id"),
                    rs.getObject("public_id", UUID.class),
                    rs.getString("title"),
                    rs.getString("brand"),
                    rs.getLong("price_krw"),
                    (Long) rs.getObject("compare_at_krw"),
                    rs.getString("thumb"),
                    rs.getBoolean("is_new")))
        .list();
  }
}
