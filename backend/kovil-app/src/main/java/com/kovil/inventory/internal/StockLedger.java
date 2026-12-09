package com.kovil.inventory.internal;

import com.kovil.inventory.api.InventoryApi;
import com.kovil.inventory.api.ProductRestocked;
import com.kovil.shared.web.ApiException;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.TreeMap;
import java.util.UUID;
import java.util.stream.Stream;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Oversell guard: holds use a conditional UPDATE (on_hand - reserved >= qty), which takes the row
 * lock and re-checks after any concurrent hold commits. Lines are locked in SKU order to avoid
 * deadlocks between overlapping carts.
 */
@Component
class StockLedger implements InventoryApi {

  private static final String OUT_OF_STOCK_DETAIL = "Not enough stock for one or more items";
  private static final String STOCK_BELOW_HELD = "STOCK_BELOW_HELD";
  private static final String STOCK_BELOW_HELD_DETAIL =
      "Stock cannot be below units held at checkout";

  private final JdbcClient jdbc;
  private final ApplicationEventPublisher events;

  StockLedger(JdbcClient jdbc, ApplicationEventPublisher events) {
    this.jdbc = jdbc;
    this.events = events;
  }

  @Override
  public int available(long skuId) {
    return jdbc.sql("SELECT on_hand - reserved FROM inventory_level WHERE sku_id = :sku")
        .param("sku", skuId)
        .query(Integer.class)
        .optional()
        .orElse(0);
  }

  @Override
  @Transactional
  public void setOnHand(long skuId, int onHand) {
    int updated =
        jdbc.sql(
                "UPDATE inventory_level SET on_hand = :qty"
                    + " WHERE sku_id = :sku AND reserved <= :qty")
            .param("sku", skuId)
            .param("qty", onHand)
            .update();
    if (updated == 0) {
      throw new ApiException(HttpStatus.CONFLICT, STOCK_BELOW_HELD, STOCK_BELOW_HELD_DETAIL);
    }
  }

  @Override
  @Transactional
  public void hold(UUID orderId, Map<Long, Integer> qtyBySku, Instant expiresAt) {
    Timestamp expiry = Timestamp.from(expiresAt);
    new TreeMap<>(qtyBySku).forEach((sku, qty) -> holdLine(orderId, sku, qty, expiry));
  }

  @Override
  @Transactional
  public void renewHold(UUID orderId, Map<Long, Integer> qtyBySku, Instant expiresAt) {
    int renewed =
        jdbc.sql(
                "UPDATE stock_reservation SET expires_at = :exp"
                    + " WHERE order_id = :oid AND state = 'HELD'")
            .param("exp", Timestamp.from(expiresAt))
            .param("oid", orderId)
            .update();
    if (renewed != qtyBySku.size()) {
      throw new ApiException(HttpStatus.CONFLICT, OUT_OF_STOCK, OUT_OF_STOCK_DETAIL);
    }
  }

  private void holdLine(UUID orderId, long skuId, int qty, Timestamp expiry) {
    int updated =
        jdbc.sql(
                "UPDATE inventory_level SET reserved = reserved + :qty"
                    + " WHERE sku_id = :sku AND on_hand - reserved >= :qty")
            .param("qty", qty)
            .param("sku", skuId)
            .update();
    if (updated == 0) {
      throw new ApiException(HttpStatus.CONFLICT, OUT_OF_STOCK, OUT_OF_STOCK_DETAIL);
    }
    jdbc.sql(
            "INSERT INTO stock_reservation (order_id, sku_id, qty, state, expires_at)"
                + " VALUES (:oid, :sku, :qty, 'HELD', :exp)")
        .param("oid", orderId)
        .param("sku", skuId)
        .param("qty", qty)
        .param("exp", expiry)
        .update();
  }

  @Override
  @Transactional
  public boolean commit(UUID orderId) {
    int lines =
        jdbc.sql(
                """
                WITH c AS (
                    UPDATE stock_reservation SET state = 'COMMITTED'
                    WHERE order_id = :oid AND state = 'HELD'
                    RETURNING sku_id, qty)
                UPDATE inventory_level i
                   SET on_hand = i.on_hand - c.qty, reserved = i.reserved - c.qty
                  FROM c WHERE i.sku_id = c.sku_id
                """)
            .param("oid", orderId)
            .update();
    return lines > 0;
  }

  @Override
  @Transactional
  public void release(UUID orderId) {
    List<UUID> freed =
        jdbc.sql(
                """
                WITH r AS (
                    UPDATE stock_reservation SET state = 'RELEASED'
                    WHERE order_id = :oid AND state = 'HELD'
                    RETURNING sku_id, qty)
                UPDATE inventory_level i SET reserved = i.reserved - r.qty
                  FROM r WHERE i.sku_id = r.sku_id
                RETURNING (SELECT p.public_id FROM product_variant v
                             JOIN products p ON p.id = v.product_id WHERE v.id = i.sku_id)
                """)
            .param("oid", orderId)
            .query(UUID.class)
            .list();
    List<UUID> returned =
        jdbc.sql(
                """
                WITH r AS (
                    UPDATE stock_reservation SET state = 'RELEASED'
                    WHERE order_id = :oid AND state = 'COMMITTED'
                    RETURNING sku_id, qty)
                UPDATE inventory_level i SET on_hand = i.on_hand + r.qty
                  FROM r WHERE i.sku_id = r.sku_id
                RETURNING (SELECT p.public_id FROM product_variant v
                             JOIN products p ON p.id = v.product_id WHERE v.id = i.sku_id)
                """)
            .param("oid", orderId)
            .query(UUID.class)
            .list();
    Stream.concat(freed.stream(), returned.stream())
        .filter(Objects::nonNull)
        .distinct()
        .forEach(productId -> events.publishEvent(new ProductRestocked(productId)));
  }
}
