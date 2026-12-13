package com.kovil.order.internal;

import com.kovil.order.api.CollectionHoldSql;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

/** Invoice facts for the anomaly monitor. Parameterized JdbcClient only. */
@Repository
class TrackingAnomalyRepository {

  // shortcut: delivered groups older than 90 days drop out of the monitor unless still held
  // (BR-22, so a held payout never leaves the staff queue), upgrade with
  // per-category indexed queries.
  private static final String FACTS_SQL =
      "SELECT so.id, o.order_no, so.seller_id, so.status, o.paid_at, so.shipped_at, so.tracking_no,"
          + " sh.status AS shipment_status,"
          + " EXISTS (SELECT 1 FROM shipment_event e WHERE e.shipment_id = sh.id"
          + " AND e.status IN ('IN_TRANSIT', 'OUT_FOR_DELIVERY')) AS collected,"
          + " CASE WHEN so.tracking_no IS NULL THEN 0 ELSE"
          + " (SELECT count(DISTINCT (o2.buyer_id, o2.address_id)) FROM seller_orders d JOIN orders o2 ON o2.id = d.order_id WHERE d.tracking_no = so.tracking_no) END"
          + " AS tracking_uses, sp.public_id AS seller_public_id,"
          + " so.collection_hold_released_at IS NOT NULL AS hold_released"
          + " FROM seller_orders so"
          + " JOIN orders o ON o.id = so.order_id"
          + " LEFT JOIN seller_profiles sp ON sp.user_id = so.seller_id"
          + " LEFT JOIN LATERAL (SELECT id, status FROM shipment WHERE seller_order_id = so.id"
          + " ORDER BY created_at DESC LIMIT 1) sh ON true"
          + " WHERE so.status IN ('PAID', 'PREPARING', 'SHIPPED')"
          + " OR (so.status = 'DELIVERED' AND (so.delivered_at > now() - INTERVAL '90 days' OR "
          + CollectionHoldSql.held("so.id")
          + "))";

  private final JdbcClient jdbc;

  TrackingAnomalyRepository(JdbcClient jdbc) {
    this.jdbc = jdbc;
  }

  List<TrackingFacts> facts() {
    return jdbc.sql(FACTS_SQL).query(TrackingAnomalyRepository::factsRow).list();
  }

  private static TrackingFacts factsRow(ResultSet rs, int n) throws SQLException {
    return new TrackingFacts(
        rs.getObject("id", UUID.class),
        rs.getString("order_no"),
        rs.getLong("seller_id"),
        OrderState.valueOf(rs.getString("status")),
        instant(rs, "paid_at"),
        instant(rs, "shipped_at"),
        rs.getString("tracking_no"),
        rs.getString("shipment_status"),
        rs.getBoolean("collected"),
        rs.getInt("tracking_uses"),
        rs.getObject("seller_public_id", UUID.class),
        rs.getBoolean("hold_released"));
  }

  private static Instant instant(ResultSet rs, String column) throws SQLException {
    Timestamp ts = rs.getTimestamp(column);
    return ts == null ? null : ts.toInstant();
  }
}
