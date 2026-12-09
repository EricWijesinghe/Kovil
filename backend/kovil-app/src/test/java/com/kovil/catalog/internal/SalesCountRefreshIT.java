package com.kovil.catalog.internal;

import static org.assertj.core.api.Assertions.assertThat;

import com.kovil.testing.PostgresIntegrationTest;
import java.time.Instant;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;
import javax.sql.DataSource;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.jdbc.datasource.DriverManagerDataSource;

/**
 * Needs Docker (CI). Sales counter follows paid, non-cancelled units; repeated refresh is
 * idempotent. CREATE TABLE IF NOT EXISTS stands in for db-scale V9400 until it is on main.
 */
class SalesCountRefreshIT extends PostgresIntegrationTest {

  private static JdbcClient jdbc;
  private static SalesCountRefresh refresh;

  @BeforeAll
  static void migrate() {
    Flyway.configure()
        .dataSource(POSTGRES.getJdbcUrl(), POSTGRES.getUsername(), POSTGRES.getPassword())
        .locations("classpath:db/migration")
        .load()
        .migrate();
    DataSource ds =
        new DriverManagerDataSource(
            POSTGRES.getJdbcUrl(), POSTGRES.getUsername(), POSTGRES.getPassword());
    jdbc = JdbcClient.create(ds);
    jdbc.sql(
            """
            CREATE TABLE IF NOT EXISTS product_sales_count (
              product_id BIGINT PRIMARY KEY REFERENCES products(id),
              sold_qty   BIGINT NOT NULL DEFAULT 0 CHECK (sold_qty >= 0)
            )
            """)
        .update();
    refresh = new SalesCountRefresh(jdbc);
  }

  @Test
  void countsPaidUnitsExcludingCancelledAndIsIdempotent() {
    long seller = user("CUSTOMER");
    long category = category();
    long product = product(seller, category, "counted");
    long sku = sku(product);
    sell(seller, sku, 3, "PAID");
    sell(seller, sku, 2, "CANCELLED");

    refresh.refresh(Instant.now());
    refresh.refresh(Instant.now());

    assertThat(soldQty(product)).isEqualTo(3L);
  }

  @Test
  void laterSalesUpdateTheCounterAndUntouchedProductsStayAbsent() {
    long seller = user("CUSTOMER");
    long category = category();
    long busy = product(seller, category, "busy");
    long quiet = product(seller, category, "quiet");
    sell(seller, sku(busy), 1, "PAID");
    refresh.refresh(Instant.now());

    sell(seller, sku(busy), 4, "PAID");
    refresh.refresh(Instant.now());

    assertThat(soldQty(busy)).isEqualTo(5L);
    assertThat(soldQty(quiet)).isNull();
  }

  private static Long soldQty(long productId) {
    return jdbc.sql("SELECT sold_qty FROM product_sales_count WHERE product_id = :p")
        .param("p", productId)
        .query(Long.class)
        .optional()
        .orElse(null);
  }

  private static long category() {
    return jdbc.sql("INSERT INTO categories (slug) VALUES (:s) RETURNING id")
        .param("s", "sales-" + UUID.randomUUID())
        .query(Long.class)
        .single();
  }

  private static long product(long seller, long category, String title) {
    return jdbc.sql(
            """
            INSERT INTO products (seller_id, category_id, status, title, price_krw)
            VALUES (:s, :c, 'LIVE', :t, 10000) RETURNING id
            """)
        .param("s", seller)
        .param("c", category)
        .param("t", title + "-" + UUID.randomUUID())
        .query(Long.class)
        .single();
  }

  private static long sku(long productId) {
    return jdbc.sql(
            """
            INSERT INTO product_variant (product_id, size, color)
            VALUES (:p, 'M', 'BLK')
            ON CONFLICT (product_id, size, color) DO UPDATE SET size = EXCLUDED.size
            RETURNING id
            """)
        .param("p", productId)
        .query(Long.class)
        .single();
  }

  /** One order with one line of {@code qty} units of the SKU, in the given order status. */
  private static void sell(long seller, long skuId, int qty, String status) {
    UUID orderId = UUID.randomUUID();
    UUID sellerOrderId = UUID.randomUUID();
    long buyer = user("CUSTOMER");
    jdbc.sql(
            """
            INSERT INTO orders (id, order_no, buyer_id, address_id, status, items_krw, total_krw,
                                reservation_expires_at, paid_at)
            VALUES (:id, :no, :b, :addr, :st, 20000, 20000, now() + interval '1 day', now())
            """)
        .param("id", orderId)
        .param("no", "ORD-" + orderId)
        .param("b", buyer)
        .param("addr", UUID.randomUUID())
        .param("st", status)
        .update();
    jdbc.sql(
            """
            INSERT INTO seller_orders (id, order_id, seller_id, status, subtotal_krw, payable_krw)
            VALUES (:id, :o, :s, 'PAID', 20000, 20000)
            """)
        .param("id", sellerOrderId)
        .param("o", orderId)
        .param("s", seller)
        .update();
    jdbc.sql(
            """
            INSERT INTO order_lines (id, order_id, seller_order_id, sku_id, sku_public_id,
                product_title, size, color, qty, unit_price_krw, line_total_krw)
            VALUES (:id, :o, :so, :sku, :spid, 't', 'M', 'BLK', :qty, 10000, 10000 * :qty)
            """)
        .param("id", UUID.randomUUID())
        .param("o", orderId)
        .param("so", sellerOrderId)
        .param("sku", skuId)
        .param("spid", UUID.randomUUID())
        .param("qty", qty)
        .update();
  }

  private static long user(String role) {
    return jdbc.sql("INSERT INTO users (phone, role) VALUES (:p, :r) RETURNING id")
        .param(
            "p", "+8210" + String.format("%08d", ThreadLocalRandom.current().nextInt(100_000_000)))
        .param("r", role)
        .query(Long.class)
        .single();
  }
}
