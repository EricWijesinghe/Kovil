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
 * Needs Docker (CI). BEST ranking over real V1..V103 tables: top-N per category, window, status and
 * LIVE filters.
 */
class BestSellerRankIT extends PostgresIntegrationTest {

  private static JdbcClient jdbc;
  private static BestSellerRanking ranking;
  private static CatalogQueryRepository repo;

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
    ranking = new BestSellerRanking(jdbc);
    repo = new CatalogQueryRepository(jdbc);
  }

  @Test
  void topNPerCategoryByPaidUnitsAndDetailFlagFollows() {
    long seller = user("CUSTOMER");
    long category = category();
    long hot = product(seller, category, "hot", "LIVE");
    long warm = product(seller, category, "warm", "LIVE");
    long cold = product(seller, category, "cold", "LIVE");
    long hidden = product(seller, category, "hidden", "DRAFT");
    long cancelledOnly = product(seller, category, "cancelled", "LIVE");
    sell(seller, sku(hot), 5, "PAID");
    sell(seller, sku(warm), 2, "PAID");
    sell(seller, sku(warm), 1, "REFUNDED");
    sell(seller, sku(cold), 1, "PAID");
    sell(seller, sku(hidden), 9, "PAID");
    sell(seller, sku(cancelledOnly), 9, "CANCELLED");

    ranking.rebuild(Instant.now());

    assertThat(rankOf(hot)).isEqualTo(1);
    assertThat(rankOf(warm)).isEqualTo(2);
    assertThat(rankOf(cold)).isEqualTo(3);
    assertThat(rankOf(hidden)).isNull();
    assertThat(rankOf(cancelledOnly)).isNull();
    assertThat(repo.detailCore(publicId(hot), "ko").orElseThrow().best()).isTrue();
    assertThat(repo.detailCore(publicId(cancelledOnly), "ko").orElseThrow().best()).isFalse();
  }

  @Test
  void capsEachCategoryAtTopN() {
    long seller = user("CUSTOMER");
    long category = category();
    for (int i = 0; i <= BestSellerRanking.TOP_N; i++) {
      long p = product(seller, category, "cap" + i, "LIVE");
      sell(seller, sku(p), i + 1, "PAID");
    }

    ranking.rebuild(Instant.now());

    Long ranked =
        jdbc.sql("SELECT count(*) FROM product_best_seller WHERE category_id = :c")
            .param("c", category)
            .query(Long.class)
            .single();
    assertThat(ranked).isEqualTo(BestSellerRanking.TOP_N);
  }

  private static Integer rankOf(long productId) {
    return jdbc.sql("SELECT rank_no FROM product_best_seller WHERE product_id = :p")
        .param("p", productId)
        .query(Integer.class)
        .optional()
        .orElse(null);
  }

  private static UUID publicId(long productId) {
    return jdbc.sql("SELECT public_id FROM products WHERE id = :p")
        .param("p", productId)
        .query(UUID.class)
        .single();
  }

  private static long category() {
    return jdbc.sql("INSERT INTO categories (slug) VALUES (:s) RETURNING id")
        .param("s", "best-" + UUID.randomUUID())
        .query(Long.class)
        .single();
  }

  private static long product(long seller, long category, String title, String status) {
    return jdbc.sql(
            """
            INSERT INTO products (seller_id, category_id, status, title, price_krw)
            VALUES (:s, :c, :st, :t, 10000) RETURNING id
            """)
        .param("s", seller)
        .param("c", category)
        .param("st", status)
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

  /** One paid (or cancelled) order with one line of {@code qty} units of the given SKU. */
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
