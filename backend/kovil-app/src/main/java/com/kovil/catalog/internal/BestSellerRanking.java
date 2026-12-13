package com.kovil.catalog.internal;

import com.kovil.catalog.api.ExposureBlockSql;
import java.sql.Timestamp;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Rebuilds product_best_seller: top TOP_N LIVE products per category by paid units in the window.
 */
@Service
class BestSellerRanking {

  static final int TOP_N = 10;
  static final int WINDOW_DAYS = 30;

  private static final String RANK_SQL =
      """
      INSERT INTO product_best_seller (product_id, category_id, rank_no, sold_qty, computed_at)
      SELECT product_id, category_id, rn, sold_qty, now() FROM (
        SELECT s.product_id, p.category_id, s.sold_qty,
          row_number() OVER (PARTITION BY p.category_id ORDER BY s.sold_qty DESC, s.product_id) AS rn
        FROM (
          SELECT v.product_id, sum(ol.qty) AS sold_qty
          FROM order_lines ol
          JOIN orders o ON o.id = ol.order_id
          JOIN product_variant v ON v.id = ol.sku_id
          WHERE o.paid_at >= :since AND o.status NOT IN ('PENDING_PAYMENT','CANCELLED','REFUNDED')
          GROUP BY v.product_id
        ) s
        JOIN products p ON p.id = s.product_id AND p.status = 'LIVE'
      """
          + ExposureBlockSql.notHidden("p")
          + " ) ranked WHERE rn <= :topN";

  private final JdbcClient jdbc;

  BestSellerRanking(JdbcClient jdbc) {
    this.jdbc = jdbc;
  }

  /** Replaces the ranking in one transaction; returns the number of ranked products. */
  @Transactional
  int rebuild(Instant now) {
    jdbc.sql("DELETE FROM product_best_seller").update();
    return jdbc.sql(RANK_SQL)
        .param("since", Timestamp.from(now.minus(WINDOW_DAYS, ChronoUnit.DAYS)))
        .param("topN", TOP_N)
        .update();
  }
}
