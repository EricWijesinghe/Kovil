package com.kovil.telecom.internal;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

/** SQL for partner orders and their status transitions. */
@Repository("telecomOrderRepository") // "orderRepository" is the order module bean
class OrderRepository {

  private static final String SELECT =
      """
      SELECT o.id, o.user_id, o.listing_id, o.partner_id, o.price_krw, l.commission_krw,
             o.status, o.partner_ref, o.created_at
        FROM telecom_order o
        JOIN telecom_listing l ON l.id = o.listing_id
      """;

  private final JdbcClient jdbc;

  OrderRepository(JdbcClient jdbc) {
    this.jdbc = jdbc;
  }

  void insertPending(UUID id, long userId, UUID listingId, UUID partnerId, long priceKrw) {
    jdbc.sql(
            """
            INSERT INTO telecom_order (id, user_id, listing_id, partner_id, price_krw)
            VALUES (:id, :user, :listing, :partner, :price)
            """)
        .param("id", id)
        .param("user", userId)
        .param("listing", listingId)
        .param("partner", partnerId)
        .param("price", priceKrw)
        .update();
  }

  void markHandedOff(UUID id, String partnerRef) {
    jdbc.sql(
            """
            UPDATE telecom_order SET status = 'HANDED_OFF', partner_ref = :ref, last_error = NULL,
                   updated_at = now()
             WHERE id = :id AND status = 'PENDING'
            """)
        .param("ref", partnerRef)
        .param("id", id)
        .update();
  }

  void markHandoffFailed(UUID id, String error) {
    jdbc.sql("UPDATE telecom_order SET last_error = :error, updated_at = now() WHERE id = :id")
        .param("error", error)
        .param("id", id)
        .update();
  }

  /** Compare-and-set: returns 0 when the stored status is no longer {@code from}. */
  int transition(UUID id, OrderStatus from, OrderStatus to) {
    return jdbc.sql(
            "UPDATE telecom_order SET status = :to, updated_at = now() WHERE id = :id AND status = :from")
        .param("to", to.name())
        .param("id", id)
        .param("from", from.name())
        .update();
  }

  Optional<OrderRow> findById(UUID id) {
    return jdbc.sql(SELECT + " WHERE o.id = :id").param("id", id).query(OrderRow.class).optional();
  }

  List<OrderRow> listForUser(long userId) {
    return jdbc.sql(SELECT + " WHERE o.user_id = :user ORDER BY o.created_at DESC LIMIT 50")
        .param("user", userId)
        .query(OrderRow.class)
        .list();
  }
}
