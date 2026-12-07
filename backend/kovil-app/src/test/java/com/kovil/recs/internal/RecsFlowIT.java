package com.kovil.recs.internal;

import static org.assertj.core.api.Assertions.assertThat;

import com.kovil.recs.api.RecsDtos.RelatedItem;
import com.kovil.testing.PostgresIntegrationTest;
import java.time.Clock;
import java.util.List;
import java.util.UUID;
import javax.sql.DataSource;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.jdbc.datasource.DriverManagerDataSource;

/** Needs Docker (CI). Rebuild over real V1..V37 tables: co-purchase, co-view, read fallback. */
class RecsFlowIT extends PostgresIntegrationTest {

  private static JdbcClient jdbc;
  private static RecsService service;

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
    service = new RecsService(new RecsRepository(jdbc), Clock.systemUTC());
  }

  @Test
  void coPurchaseAndCoViewRankAndFallBack() {
    long seller = user("+8210" + digits(), "SELLER");
    long buyer1 = user("+8210" + digits(), "CUSTOMER");
    long buyer2 = user("+8210" + digits(), "CUSTOMER");
    long category =
        jdbc.sql("INSERT INTO categories (slug) VALUES (:s) RETURNING id")
            .param("s", "cat-" + UUID.randomUUID())
            .query(Long.class)
            .single();
    UUID p1 = product(seller, category, "A");
    UUID p2 = product(seller, category, "B");
    UUID p3 = product(seller, category, "C");
    long v1 = sku(p1);
    long v2 = sku(p2);
    long v3 = sku(p3);
    order(buyer1, seller, v1, v2);
    order(buyer2, seller, v1, v3);
    UUID shopper = UUID.randomUUID();
    view(shopper, p1);
    view(shopper, p3);
    view(UUID.randomUUID(), p1);

    service.rebuild();

    List<RelatedItem> items = service.related(p1, "ko").items();
    assertThat(items).extracting(RelatedItem::id).containsExactly(p3, p2);
    assertThat(items.get(0).source()).isEqualTo(RelatedRanker.CO_PURCHASE);
    assertThat(service.related(p3, "ko").items())
        .extracting(RelatedItem::id)
        .contains(p1)
        .doesNotContain(p3);
  }

  private static UUID product(long seller, long category, String title) {
    return jdbc.sql(
            """
            INSERT INTO products (seller_id, category_id, status, title, price_krw)
            VALUES (:s, :c, 'LIVE', :t, 10000) RETURNING public_id
            """)
        .param("s", seller)
        .param("c", category)
        .param("t", title)
        .query(UUID.class)
        .single();
  }

  private static long sku(UUID publicProduct) {
    return jdbc.sql(
            """
            INSERT INTO product_variant (product_id, size, color)
            SELECT id, 'M', 'BLK' FROM products WHERE public_id = :p RETURNING id
            """)
        .param("p", publicProduct)
        .query(Long.class)
        .single();
  }

  private static void order(long buyer, long seller, long... skus) {
    UUID orderId = UUID.randomUUID();
    UUID sellerOrderId = UUID.randomUUID();
    jdbc.sql(
            """
            INSERT INTO orders (id, order_no, buyer_id, address_id, status, items_krw, total_krw,
                                reservation_expires_at, paid_at)
            VALUES (:id, :no, :b, :addr, 'PAID', 20000, 20000, now() + interval '1 day', now())
            """)
        .param("id", orderId)
        .param("no", "ORD-" + orderId)
        .param("b", buyer)
        .param("addr", UUID.randomUUID())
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
    for (long sku : skus) {
      jdbc.sql(
              """
              INSERT INTO order_lines (id, order_id, seller_order_id, sku_id, sku_public_id,
                  product_title, size, color, qty, unit_price_krw, line_total_krw)
              VALUES (:id, :o, :so, :sku, :spid, 't', 'M', 'BLK', 1, 10000, 10000)
              """)
          .param("id", UUID.randomUUID())
          .param("o", orderId)
          .param("so", sellerOrderId)
          .param("sku", sku)
          .param("spid", UUID.randomUUID())
          .update();
    }
  }

  private static void view(UUID anon, UUID publicProduct) {
    jdbc.sql(
            """
            INSERT INTO analytics_event (id, event_type, source, anon_id, product_id)
            SELECT :id, 'PRODUCT_VIEW', 'CLIENT', :anon, id FROM products WHERE public_id = :p
            """)
        .param("id", UUID.randomUUID())
        .param("anon", anon)
        .param("p", publicProduct)
        .update();
  }

  private static long user(String phone, String role) {
    return jdbc.sql("INSERT INTO users (phone, role) VALUES (:p, :r) RETURNING id")
        .param("p", phone)
        .param("r", role)
        .query(Long.class)
        .single();
  }

  private static String digits() {
    return String.valueOf(System.nanoTime() % 100_000_000L + 100_000_000L);
  }
}
