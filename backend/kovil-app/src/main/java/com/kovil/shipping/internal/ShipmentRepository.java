package com.kovil.shipping.internal;

import com.kovil.integration.carrier.api.CarrierCode;
import com.kovil.shipping.api.ShipmentStatus;
import com.kovil.shipping.api.ShipmentView;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

/** JdbcClient access to shipment, shipment_event and the seller_orders columns it moves. */
@Repository
class ShipmentRepository {

  private final JdbcClient jdbc;

  ShipmentRepository(JdbcClient jdbc) {
    this.jdbc = jdbc;
  }

  /**
   * @return true when a new waybill row was inserted
   */
  boolean insertIfAbsent(UUID id, UUID sellerOrderId, CarrierCode carrier, String trackingNo) {
    return jdbc.sql(
                """
            INSERT INTO shipment (id, seller_order_id, carrier_code, tracking_no)
            VALUES (:id, :so, :carrier, :tracking)
            ON CONFLICT (carrier_code, tracking_no) DO NOTHING
            """)
            .param("id", id)
            .param("so", sellerOrderId)
            .param("carrier", carrier.name())
            .param("tracking", trackingNo)
            .update()
        == 1;
  }

  /** Returns the order id and status of a seller order, or empty when it does not exist. */
  Optional<SellerOrderRef> findSellerOrder(UUID sellerOrderId) {
    return jdbc.sql("SELECT order_id, status FROM seller_orders WHERE id = :id")
        .param("id", sellerOrderId)
        .query(
            (rs, n) ->
                new SellerOrderRef(rs.getObject("order_id", UUID.class), rs.getString("status")))
        .optional();
  }

  /**
   * Claims due waybills by pushing next_poll_at to the lease end, so no other worker polls them
   * while the vendor call runs outside any transaction.
   */
  List<ShipmentRow> claimDue(Instant now, Instant leaseUntil, int limit) {
    return jdbc.sql(
            """
            UPDATE shipment SET next_poll_at = :lease
            WHERE id IN (
              SELECT id FROM shipment
              WHERE status <> 'DELIVERED' AND next_poll_at <= :now
              ORDER BY next_poll_at
              LIMIT :limit
              FOR UPDATE SKIP LOCKED)
            RETURNING id, seller_order_id, carrier_code, tracking_no, poll_failures
            """)
        .param("lease", Timestamp.from(leaseUntil))
        .param("now", Timestamp.from(now))
        .param("limit", limit)
        .query(
            (rs, n) ->
                new ShipmentRow(
                    rs.getObject("id", UUID.class),
                    rs.getObject("seller_order_id", UUID.class),
                    CarrierCode.valueOf(rs.getString("carrier_code")),
                    rs.getString("tracking_no"),
                    rs.getInt("poll_failures")))
        .list();
  }

  void recordPoll(
      UUID id, ShipmentStatus status, Instant deliveredAt, int failures, Instant nextPollAt) {
    jdbc.sql(
            """
            UPDATE shipment
            SET status = :status, delivered_at = :delivered, poll_failures = :failures,
                next_poll_at = :next, updated_at = now(), version = version + 1
            WHERE id = :id
            """)
        .param("id", id)
        .param("status", status.name())
        .param("delivered", deliveredAt == null ? null : Timestamp.from(deliveredAt))
        .param("failures", failures)
        .param("next", Timestamp.from(nextPollAt))
        .update();
  }

  void insertEvent(UUID shipmentId, Instant occurredAt, ShipmentStatus status) {
    jdbc.sql(
            """
            INSERT INTO shipment_event (shipment_id, occurred_at, status)
            VALUES (:id, :at, :status) ON CONFLICT DO NOTHING
            """)
        .param("id", shipmentId)
        .param("at", Timestamp.from(occurredAt))
        .param("status", status.name())
        .update();
  }

  void recordFailure(UUID id, int failures, Instant nextPollAt) {
    jdbc.sql("UPDATE shipment SET poll_failures = :failures, next_poll_at = :next WHERE id = :id")
        .param("id", id)
        .param("failures", failures)
        .param("next", Timestamp.from(nextPollAt))
        .update();
  }

  /** Order and buyer of a seller order that just became DELIVERED. */
  record DeliveredOrder(UUID orderId, long buyerId) {}

  /** Moves a SHIPPED seller order to DELIVERED. @return the order when the row changed */
  Optional<DeliveredOrder> markSellerOrderDelivered(UUID sellerOrderId, Instant deliveredAt) {
    return jdbc.sql(
            """
            UPDATE seller_orders
            SET status = 'DELIVERED', delivered_at = :at, updated_at = now(), version = version + 1
            WHERE id = :id AND status = 'SHIPPED'
            RETURNING order_id, (SELECT buyer_id FROM orders WHERE orders.id = seller_orders.order_id) AS buyer_id
            """)
        .param("id", sellerOrderId)
        .param("at", Timestamp.from(deliveredAt))
        .query(
            (rs, n) ->
                new DeliveredOrder(rs.getObject("order_id", UUID.class), rs.getLong("buyer_id")))
        .optional();
  }

  boolean orderOwnedBy(UUID orderId, long buyerId) {
    return jdbc.sql("SELECT EXISTS (SELECT 1 FROM orders WHERE id = :id AND buyer_id = :buyer)")
        .param("id", orderId)
        .param("buyer", buyerId)
        .query(Boolean.class)
        .single();
  }

  List<ShipmentView> listForOrder(UUID orderId) {
    return jdbc.sql(
            """
            SELECT s.id, s.carrier_code, s.tracking_no, s.status, s.delivered_at
            FROM shipment s JOIN seller_orders so ON so.id = s.seller_order_id
            WHERE so.order_id = :order
            ORDER BY s.created_at
            """)
        .param("order", orderId)
        .query(
            (rs, n) ->
                new ShipmentView(
                    rs.getObject("id", UUID.class),
                    CarrierCode.valueOf(rs.getString("carrier_code")),
                    rs.getString("tracking_no"),
                    ShipmentStatus.valueOf(rs.getString("status")),
                    rs.getTimestamp("delivered_at") == null
                        ? null
                        : rs.getTimestamp("delivered_at").toInstant()))
        .list();
  }

  /**
   * Confirms SHIPPED-then-DELIVERED seller orders whose delivery is older than the cutoff and that
   * have no open return. Locks and updates in one statement, so concurrent runs skip each other.
   */
  List<ConfirmedRef> confirmDue(Instant now, Instant cutoff, int limit) {
    return jdbc.sql(
            """
            WITH due AS (
              SELECT so.id FROM seller_orders so
              WHERE so.status = 'DELIVERED' AND so.delivered_at <= :cutoff
                AND NOT EXISTS (
                  SELECT 1 FROM return_request r
                  WHERE r.seller_order_id = so.id
                    AND r.status IN ('REQUESTED','APPROVED','PICKUP_SCHEDULED','RECEIVED'))
              ORDER BY so.delivered_at
              LIMIT :limit
              FOR UPDATE SKIP LOCKED)
            UPDATE seller_orders so
            SET status = 'PURCHASE_CONFIRMED', confirmed_at = :now, release_at = :now,
                updated_at = now(), version = so.version + 1
            FROM due
            WHERE so.id = due.id
            RETURNING so.id, so.order_id
            """)
        .param("now", Timestamp.from(now))
        .param("cutoff", Timestamp.from(cutoff))
        .param("limit", limit)
        .query(
            (rs, n) ->
                new ConfirmedRef(
                    rs.getObject("id", UUID.class), rs.getObject("order_id", UUID.class)))
        .list();
  }

  record SellerOrderRef(UUID orderId, String status) {}

  record ConfirmedRef(UUID sellerOrderId, UUID orderId) {}
}
