package com.kovil.testsupport;

import java.util.UUID;
import org.springframework.jdbc.core.simple.JdbcClient;

/** One delivered order with one seller group; lines and returns are added per test. */
public record ReturnSeed(
    JdbcClient jdbc,
    UUID orderId,
    String orderNo,
    UUID sellerOrderId,
    long buyer,
    long seller,
    long sku) {

  public static ReturnSeed order(JdbcClient jdbc) {
    long buyer = user(jdbc);
    long seller = user(jdbc);
    long category =
        jdbc.sql("INSERT INTO categories (slug) VALUES (:s) RETURNING id")
            .param("s", "ar-" + System.nanoTime())
            .query(Long.class)
            .single();
    long product =
        jdbc.sql(
                "INSERT INTO products (seller_id, category_id, title, price_krw, status)"
                    + " VALUES (:seller, :cat, 'Coat', 30000, 'LIVE') RETURNING id")
            .param("seller", seller)
            .param("cat", category)
            .query(Long.class)
            .single();
    long sku =
        jdbc.sql(
                "INSERT INTO product_variant (product_id, size, color, stock)"
                    + " VALUES (:p, 'M', 'Black', 9) RETURNING id")
            .param("p", product)
            .query(Long.class)
            .single();
    UUID orderId = UUID.randomUUID();
    String orderNo = "AR-" + orderId;
    jdbc.sql(
            """
            INSERT INTO orders (id, order_no, buyer_id, address_id, status, items_krw, discount_krw,
              total_krw, reservation_expires_at, paid_at)
            VALUES (:id, :no, :buyer, :addr, 'DELIVERED', 60000, 0, 60000, now(), now())
            """)
        .param("id", orderId)
        .param("no", orderNo)
        .param("buyer", buyer)
        .param("addr", UUID.randomUUID())
        .update();
    UUID sellerOrderId = UUID.randomUUID();
    jdbc.sql(
            """
            INSERT INTO seller_orders (id, order_id, seller_id, status, subtotal_krw, payable_krw)
            VALUES (:id, :order, :seller, 'DELIVERED', 60000, 60000)
            """)
        .param("id", sellerOrderId)
        .param("order", orderId)
        .param("seller", seller)
        .update();
    return new ReturnSeed(jdbc, orderId, orderNo, sellerOrderId, buyer, seller, sku);
  }

  /** A 1-qty request on a fresh 1-qty line of the same group (one open request per line). */
  public UUID returnRequest(String kind, String status) {
    return returnOn(newLine(1), kind, status, 1);
  }

  /** Adds a line of {@code qty} x 30,000 to the seller group. */
  public UUID newLine(int qty) {
    UUID id = UUID.randomUUID();
    jdbc.sql(
            """
            INSERT INTO order_lines (id, order_id, seller_order_id, sku_id, sku_public_id,
              product_title, size, color, qty, unit_price_krw, line_total_krw)
            VALUES (:id, :order, :so, :sku, gen_random_uuid(), 'Coat', 'M', 'Black', :qty, 30000,
              30000 * :qty)
            """)
        .param("id", id)
        .param("order", orderId)
        .param("so", sellerOrderId)
        .param("sku", sku)
        .param("qty", qty)
        .update();
    return id;
  }

  /** Inserts a request on the line. Exchanges swap to the same variant. */
  public UUID returnOn(UUID line, String kind, String status, int qty) {
    UUID id = UUID.randomUUID();
    jdbc.sql(
            """
            INSERT INTO return_request (id, order_id, seller_order_id, order_line_id, buyer_id,
              seller_id, kind, reason_code, qty, exchange_sku_id, status)
            VALUES (:id, :order, :so, :line, :buyer, :seller, :kind, 'CHANGED_MIND', :qty,
              CASE WHEN CAST(:kind AS TEXT) = 'EXCHANGE' THEN CAST(:sku AS BIGINT) END, :status)
            """)
        .param("id", id)
        .param("order", orderId)
        .param("so", sellerOrderId)
        .param("line", line)
        .param("buyer", buyer)
        .param("seller", seller)
        .param("kind", kind)
        .param("sku", sku)
        .param("qty", qty)
        .param("status", status)
        .update();
    return id;
  }

  private static long user(JdbcClient jdbc) {
    return jdbc.sql("INSERT INTO users (phone) VALUES (:p) RETURNING id")
        .param("p", "+8210" + System.nanoTime() % 100_000_000L)
        .query(Long.class)
        .single();
  }
}
