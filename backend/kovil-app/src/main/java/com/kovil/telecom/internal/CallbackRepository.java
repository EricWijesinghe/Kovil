package com.kovil.telecom.internal;

import java.util.UUID;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

/** Dedupe ledger for partner callbacks. */
@Repository
class CallbackRepository {

  private final JdbcClient jdbc;

  CallbackRepository(JdbcClient jdbc) {
    this.jdbc = jdbc;
  }

  /** Returns 1 when the event is new, 0 when the partner already sent it. */
  int insertIfNew(UUID partnerId, String eventId, UUID orderId, OrderStatus status) {
    return jdbc.sql(
            """
            INSERT INTO telecom_callback (partner_id, event_id, order_id, status)
            VALUES (:partner, :event, :order, :status)
            ON CONFLICT (partner_id, event_id) DO NOTHING
            """)
        .param("partner", partnerId)
        .param("event", eventId)
        .param("order", orderId)
        .param("status", status.name())
        .update();
  }
}
