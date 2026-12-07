package com.kovil.analytics.internal;

import com.kovil.shared.id.Ids;
import java.util.UUID;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

/** Writes to the partitioned analytics_event table. Server rows are deduped per order and type. */
@Repository
class EventRepository {

  private static final String INSERT_CLIENT =
      """
      INSERT INTO analytics_event (id, event_type, source, anon_id, click_id, product_id)
      VALUES (:id, :type, 'CLIENT', :anonId, :clickId, :productId)
      """;

  private static final String INSERT_SERVER =
      """
      INSERT INTO analytics_event (id, event_type, source, order_id, amount_krw)
      SELECT :id, :type, 'SERVER', :orderId, :amount
       WHERE NOT EXISTS (
             SELECT 1 FROM analytics_event WHERE order_id = :orderId AND event_type = :type)
      """;

  private final JdbcClient jdbc;

  EventRepository(JdbcClient jdbc) {
    this.jdbc = jdbc;
  }

  void insertClient(EventType type, UUID anonId, UUID clickId, long productId) {
    jdbc.sql(INSERT_CLIENT)
        .param("id", Ids.newUuidV7())
        .param("type", type.name())
        .param("anonId", anonId)
        .param("clickId", clickId)
        .param("productId", productId)
        .update();
  }

  /**
   * Returns false when this order already has a row of this type (at-least-once listener replay).
   */
  boolean insertServer(EventType type, UUID orderId, long amountKrw) {
    return jdbc.sql(INSERT_SERVER)
            .param("id", Ids.newUuidV7())
            .param("type", type.name())
            .param("orderId", orderId)
            .param("amount", amountKrw)
            .update()
        == 1;
  }
}
