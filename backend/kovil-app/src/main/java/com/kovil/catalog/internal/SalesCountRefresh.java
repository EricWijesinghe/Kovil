package com.kovil.catalog.internal;

import java.sql.Timestamp;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Keeps product_sales_count in step with paid orders. Recomputes the absolute paid units of every
 * product with a paid line in the lookback window, so re-running (or two tasks running) is
 * idempotent. Refunds on orders paid before the window are not picked up until the next backfill.
 */
@Service
@ConditionalOnProperty(name = "kovil.scale.sales-count.enabled", havingValue = "true")
class SalesCountRefresh {

  static final int LOOKBACK_MINUTES = 15;

  private static final String REFRESH_SQL =
      """
      WITH affected AS (
        SELECT DISTINCT v.product_id
        FROM orders o
        JOIN order_lines ol ON ol.order_id = o.id
        JOIN product_variant v ON v.id = ol.sku_id
        WHERE o.paid_at >= :since
      ),
      totals AS (
        SELECT a.product_id, coalesce(sum(ol.qty) FILTER (WHERE o.id IS NOT NULL), 0) AS sold_qty
        FROM affected a
        LEFT JOIN product_variant v ON v.product_id = a.product_id
        LEFT JOIN order_lines ol ON ol.sku_id = v.id
        LEFT JOIN orders o ON o.id = ol.order_id
          AND o.paid_at IS NOT NULL AND o.status NOT IN ('PENDING_PAYMENT','CANCELLED','REFUNDED')
        GROUP BY a.product_id
      )
      INSERT INTO product_sales_count (product_id, sold_qty)
      SELECT product_id, sold_qty FROM totals
      ON CONFLICT (product_id) DO UPDATE SET sold_qty = EXCLUDED.sold_qty
      """;

  private final JdbcClient jdbc;

  SalesCountRefresh(JdbcClient jdbc) {
    this.jdbc = jdbc;
  }

  /** Returns the number of products written. */
  @Transactional
  int refresh(Instant now) {
    Timestamp since = Timestamp.from(now.minus(LOOKBACK_MINUTES, ChronoUnit.MINUTES));
    return jdbc.sql(REFRESH_SQL).param("since", since).update();
  }
}
