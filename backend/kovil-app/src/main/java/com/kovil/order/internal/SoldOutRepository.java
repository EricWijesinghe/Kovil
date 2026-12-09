package com.kovil.order.internal;

import java.sql.Timestamp;
import java.time.Instant;
import java.util.UUID;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

/** Sold-out events and the 30-day counts behind the seller rate. Parameterized JdbcClient only. */
@Repository
class SoldOutRepository {

  private final JdbcClient jdbc;

  SoldOutRepository(JdbcClient jdbc) {
    this.jdbc = jdbc;
  }

  void insert(UUID id, UUID sellerOrderId, long sellerId, SoldOutReason reason) {
    jdbc.sql(
            "INSERT INTO sold_out_event (id, seller_order_id, seller_id, reason_code)"
                + " VALUES (:id, :so, :seller, :reason)")
        .param("id", id)
        .param("so", sellerOrderId)
        .param("seller", sellerId)
        .param("reason", reason.name())
        .update();
  }

  long countSoldOut(long sellerId, Instant since) {
    return jdbc.sql(
            "SELECT count(*) FROM sold_out_event WHERE seller_id = :seller AND created_at >= :since")
        .param("seller", sellerId)
        .param("since", Timestamp.from(since))
        .query(Long.class)
        .single();
  }

  long countOrders(long sellerId, Instant since) {
    return jdbc.sql(
            "SELECT count(*) FROM seller_orders WHERE seller_id = :seller AND created_at >= :since")
        .param("seller", sellerId)
        .param("since", Timestamp.from(since))
        .query(Long.class)
        .single();
  }
}
