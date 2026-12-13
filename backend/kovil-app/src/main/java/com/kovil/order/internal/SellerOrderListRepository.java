package com.kovil.order.internal;

import com.kovil.order.api.OrderDtos.SellerOrderCounts;
import com.kovil.order.internal.OrderRows.SellerOrderRow;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

/** Seller order list with filters and tab counts (S-19 PC table). Parameterized JdbcClient only. */
@Repository
class SellerOrderListRepository {

  /** Default 발송 기한 when the seller never saved store settings (V10391 column default). */
  static final int DEFAULT_DISPATCH_DAYS = 2;

  private static final String PAGE_SQL =
      """
      SELECT so.id, so.order_id, so.seller_id, so.status, so.subtotal_krw, so.carrier_code,
             so.tracking_no, so.shipped_at,
             (SELECT max(sh.delivered_at) FROM shipment sh WHERE sh.seller_order_id = so.id) AS delivered_at,
             o.order_no, o.paid_at,
             (SELECT p.method FROM payment p JOIN payment_intent pi ON pi.id = p.intent_id
               WHERE pi.order_id = so.order_id ORDER BY p.created_at DESC LIMIT 1) AS payment_method,
             COALESCE((SELECT st.dispatch_deadline_days FROM seller_store_settings st
               WHERE st.user_id = so.seller_id), :defaultDays) AS dispatch_days
        FROM seller_orders so
        JOIN orders o ON o.id = so.order_id
       WHERE so.seller_id = :seller
         AND so.status <> 'PENDING_PAYMENT'
         AND (CAST(:status AS text) IS NULL OR so.status = CAST(:status AS text))
         AND (CAST(:since AS timestamptz) IS NULL OR so.created_at >= CAST(:since AS timestamptz))
         AND (CAST(:like AS text) IS NULL OR o.order_no ILIKE CAST(:like AS text)
              OR EXISTS (SELECT 1 FROM order_lines ol JOIN product_variant v ON v.id = ol.sku_id
                          JOIN products pr ON pr.id = v.product_id
                         WHERE ol.order_id = so.order_id AND pr.seller_id = so.seller_id
                           AND pr.title ILIKE CAST(:like AS text)))
         AND (CAST(:after AS uuid) IS NULL
              OR (so.created_at, so.id) < (SELECT created_at, id FROM seller_orders WHERE id = CAST(:after AS uuid)))
       ORDER BY so.created_at DESC, so.id DESC
       LIMIT :limit
      """;

  private static final String COUNTS_SQL =
      """
      SELECT COUNT(*) FILTER (WHERE status = 'PAID'),
             COUNT(*) FILTER (WHERE status = 'PREPARING'),
             COUNT(*) FILTER (WHERE status = 'SHIPPED'),
             COUNT(*) FILTER (WHERE status = 'DELIVERED'),
             (SELECT COUNT(*) FROM order_cancel_request r WHERE r.status = 'PENDING'
                AND EXISTS (SELECT 1 FROM seller_orders s2
                             WHERE s2.order_id = r.order_id AND s2.seller_id = :seller))
        FROM seller_orders WHERE seller_id = :seller
      """;

  /** One list row: the group plus buyer-order facts the PC table shows. */
  record ListRow(
      SellerOrderRow group,
      String orderNo,
      Instant paidAt,
      String paymentMethod,
      int dispatchDays) {}

  private final JdbcClient jdbc;

  SellerOrderListRepository(JdbcClient jdbc) {
    this.jdbc = jdbc;
  }

  List<ListRow> page(long sellerId, SellerOrderListFilter filter, UUID after, int limit) {
    return jdbc.sql(PAGE_SQL)
        .param("seller", sellerId)
        .param("status", filter.status() == null ? null : filter.status().name())
        .param("since", filter.since() == null ? null : Timestamp.from(filter.since()))
        .param("like", filter.likePattern())
        .param("after", after)
        .param("limit", limit)
        .param("defaultDays", DEFAULT_DISPATCH_DAYS)
        .query(SellerOrderListRepository::row)
        .list();
  }

  SellerOrderCounts counts(long sellerId) {
    return jdbc.sql(COUNTS_SQL)
        .param("seller", sellerId)
        .query(
            (rs, n) ->
                new SellerOrderCounts(
                    rs.getLong(1), rs.getLong(2), rs.getLong(3), rs.getLong(4), rs.getLong(5)))
        .single();
  }

  private static ListRow row(ResultSet rs, int n) throws SQLException {
    SellerOrderRow group =
        new SellerOrderRow(
            rs.getObject("id", UUID.class),
            rs.getObject("order_id", UUID.class),
            rs.getLong("seller_id"),
            OrderState.valueOf(rs.getString("status")),
            rs.getLong("subtotal_krw"),
            rs.getString("carrier_code"),
            rs.getString("tracking_no"),
            instant(rs, "shipped_at"),
            instant(rs, "delivered_at"),
            instant(rs, "paid_at"));
    return new ListRow(
        group,
        rs.getString("order_no"),
        instant(rs, "paid_at"),
        rs.getString("payment_method"),
        rs.getInt("dispatch_days"));
  }

  private static Instant instant(ResultSet rs, String column) throws SQLException {
    Timestamp ts = rs.getTimestamp(column);
    return ts == null ? null : ts.toInstant();
  }
}
