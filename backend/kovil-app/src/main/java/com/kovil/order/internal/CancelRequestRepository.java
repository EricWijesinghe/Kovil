package com.kovil.order.internal;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

/** Buyer cancel requests (S-24). Parameterized JdbcClient only. */
@Repository
class CancelRequestRepository {

  static final String PENDING = "PENDING";
  static final String APPROVED = "APPROVED";
  static final String REJECTED = "REJECTED";

  record CancelRequestRow(
      UUID id,
      UUID orderId,
      UUID sellerOrderId,
      long sellerId,
      String reasonCode,
      String status,
      Instant createdAt) {}

  private static final String COLUMNS =
      "id, order_id, seller_order_id, seller_id, reason_code, status, created_at";

  private final JdbcClient jdbc;

  CancelRequestRepository(JdbcClient jdbc) {
    this.jdbc = jdbc;
  }

  void insert(UUID id, UUID orderId, UUID sellerOrderId, long sellerId, String reasonCode) {
    jdbc.sql(
            "INSERT INTO order_cancel_request (id, order_id, seller_order_id, seller_id, reason_code)"
                + " VALUES (:id, :order, :so, :seller, :reason)")
        .param("id", id)
        .param("order", orderId)
        .param("so", sellerOrderId)
        .param("seller", sellerId)
        .param("reason", reasonCode)
        .update();
  }

  boolean hasOpenFor(UUID sellerOrderId) {
    return jdbc.sql(
                "SELECT count(*) FROM order_cancel_request WHERE seller_order_id = :so AND status = :st")
            .param("so", sellerOrderId)
            .param("st", PENDING)
            .query(Long.class)
            .single()
        > 0;
  }

  Optional<CancelRequestRow> lockForSeller(UUID id, long sellerId) {
    return jdbc.sql(
            "SELECT "
                + COLUMNS
                + " FROM order_cancel_request WHERE id = :id AND seller_id = :seller FOR UPDATE")
        .param("id", id)
        .param("seller", sellerId)
        .query(CancelRequestRepository::row)
        .optional();
  }

  List<CancelRequestRow> pendingForSeller(long sellerId, int limit) {
    return jdbc.sql(
            "SELECT "
                + COLUMNS
                + " FROM order_cancel_request WHERE seller_id = :seller AND status = :st"
                + " ORDER BY created_at, id LIMIT :limit")
        .param("seller", sellerId)
        .param("st", PENDING)
        .param("limit", limit)
        .query(CancelRequestRepository::row)
        .list();
  }

  void decide(UUID id, String status, String carrierCode, String trackingNo) {
    jdbc.sql(
            "UPDATE order_cancel_request SET status = :st, carrier_code = :carrier,"
                + " tracking_no = :tracking, decided_at = now() WHERE id = :id")
        .param("st", status)
        .param("carrier", carrierCode)
        .param("tracking", trackingNo)
        .param("id", id)
        .update();
  }

  private static CancelRequestRow row(ResultSet rs, int n) throws SQLException {
    Timestamp created = rs.getTimestamp("created_at");
    return new CancelRequestRow(
        rs.getObject("id", UUID.class),
        rs.getObject("order_id", UUID.class),
        rs.getObject("seller_order_id", UUID.class),
        rs.getLong("seller_id"),
        rs.getString("reason_code"),
        rs.getString("status"),
        created.toInstant());
  }
}
