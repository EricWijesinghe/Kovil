package com.kovil.order.internal;

import java.sql.Timestamp;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
class ShipDeadlineRepository {

  record OpenGroup(UUID sellerOrderId, UUID orderId, long sellerId, long buyerId, Instant paidAt) {}

  private final JdbcClient jdbc;

  ShipDeadlineRepository(JdbcClient jdbc) {
    this.jdbc = jdbc;
  }

  /** Unshipped groups paid at or before {@code paidBefore}, oldest first, bounded per scan. */
  List<OpenGroup> openGroupsPaidBefore(Instant paidBefore, int limit) {
    return jdbc.sql(
            "SELECT so.id, so.order_id, so.seller_id, o.buyer_id, o.paid_at"
                + " FROM seller_orders so JOIN orders o ON o.id = so.order_id"
                + " WHERE so.status IN ('PAID', 'PREPARING') AND so.tracking_no IS NULL"
                + " AND o.paid_at <= :paidBefore ORDER BY o.paid_at LIMIT :limit")
        .param("paidBefore", Timestamp.from(paidBefore))
        .param("limit", limit)
        .query(
            (rs, n) ->
                new OpenGroup(
                    rs.getObject("id", UUID.class),
                    rs.getObject("order_id", UUID.class),
                    rs.getLong("seller_id"),
                    rs.getLong("buyer_id"),
                    rs.getTimestamp("paid_at").toInstant()))
        .list();
  }

  /** Records one alert per group and kind. False when it was already recorded. */
  boolean recordAlert(UUID sellerOrderId, ShipDeadline.Kind kind, Instant at) {
    int inserted =
        jdbc.sql(
                "INSERT INTO ship_deadline_alert (seller_order_id, kind, created_at)"
                    + " VALUES (:id, :kind, :at) ON CONFLICT DO NOTHING")
            .param("id", sellerOrderId)
            .param("kind", kind.name())
            .param("at", Timestamp.from(at))
            .update();
    return inserted == 1;
  }
}
