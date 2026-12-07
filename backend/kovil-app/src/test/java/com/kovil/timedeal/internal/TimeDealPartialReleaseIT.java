package com.kovil.timedeal.internal;

import static org.assertj.core.api.Assertions.assertThat;

import com.kovil.shared.id.Ids;
import com.kovil.testing.PostgresIntegrationTest;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Map;
import java.util.UUID;
import javax.sql.DataSource;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.jdbc.datasource.DriverManagerDataSource;

/** Partial-quantity return restores only the returned units of a deal line (ADR-MRP-1 item 4). */
class TimeDealPartialReleaseIT extends PostgresIntegrationTest {

  private static final Instant NOW = Instant.parse("2026-12-07T00:00:00Z");
  private static final long PRICE = 50_000L;
  private static final long DEAL_PRICE = 30_000L;

  private static JdbcClient jdbc;
  private static TimeDealService deals;
  private static TimeDealRepository repo;

  @BeforeAll
  static void setUp() {
    Flyway.configure()
        .dataSource(POSTGRES.getJdbcUrl(), POSTGRES.getUsername(), POSTGRES.getPassword())
        .locations("classpath:db/migration")
        .load()
        .migrate();
    DataSource ds =
        new DriverManagerDataSource(
            POSTGRES.getJdbcUrl(), POSTGRES.getUsername(), POSTGRES.getPassword());
    jdbc = JdbcClient.create(ds);
    repo = new TimeDealRepository(jdbc);
    deals = new TimeDealService(repo, Clock.fixed(NOW, ZoneOffset.UTC));
  }

  @Test
  void partialReturnRestoresReturnedUnitsThenFullReturnRestoresTheRest() {
    // Arrange: 3 units bought in one order
    long sku = sku();
    deal(sku, 10, 5);
    long buyer = user();
    UUID order = Ids.newUuidV7();
    deals.reserve(order, buyer, Map.of(sku, 3));
    deals.confirm(order);
    assertThat(soldAndReserved(sku)).containsExactly(3, 0);

    // Act: one unit comes back
    deals.releaseQty(order, sku, 1);

    // Assert: stock and the purchase both drop by one; the other two stay sold
    assertThat(soldAndReserved(sku)).containsExactly(2, 0);
    assertThat(soldQty(order, sku)).isEqualTo(2);

    // Act: the rest of the line comes back
    deals.releaseLine(order, sku);

    // Assert
    assertThat(soldAndReserved(sku)).containsExactly(0, 0);
    assertThat(soldQty(order, sku)).isZero();
  }

  @Test
  void partialReleaseNeverTakesMoreThanTheSoldQuantity() {
    // Arrange: 2 units sold
    long sku = sku();
    deal(sku, 10, 5);
    long buyer = user();
    UUID order = Ids.newUuidV7();
    deals.reserve(order, buyer, Map.of(sku, 2));
    deals.confirm(order);

    // Act: asking for the full quantity is a no-op for the partial path
    deals.releaseQty(order, sku, 2);

    // Assert: the guard keeps at least one unit on the purchase, so nothing changes
    assertThat(soldAndReserved(sku)).containsExactly(2, 0);
    assertThat(soldQty(order, sku)).isEqualTo(2);
  }

  private static int soldQty(UUID order, long sku) {
    return jdbc.sql(
            "SELECT COALESCE(SUM(p.qty), 0) FROM time_deal_purchase p"
                + " JOIN time_deal_item i ON i.id = p.item_id"
                + " WHERE p.order_id = :o AND i.sku_id = :s AND p.status = 'SOLD'")
        .param("o", order)
        .param("s", sku)
        .query(Integer.class)
        .single();
  }

  private static long user() {
    return jdbc.sql("INSERT INTO users (phone) VALUES (:p) RETURNING id")
        .param("p", "+8210" + System.nanoTime() % 100_000_000L)
        .query(Long.class)
        .single();
  }

  private static long sku() {
    long seller = user();
    long category =
        jdbc.sql("INSERT INTO categories (slug) VALUES (:s) RETURNING id")
            .param("s", "c-" + System.nanoTime())
            .query(Long.class)
            .single();
    long product =
        jdbc.sql(
                "INSERT INTO products (seller_id, category_id, title, price_krw, status)"
                    + " VALUES (:seller, :cat, 'Coat', :price, 'LIVE') RETURNING id")
            .param("seller", seller)
            .param("cat", category)
            .param("price", PRICE)
            .query(Long.class)
            .single();
    return jdbc.sql(
            "INSERT INTO product_variant (product_id, size, color, stock) VALUES (:p, 'M', 'Black', 9)"
                + " RETURNING id")
        .param("p", product)
        .query(Long.class)
        .single();
  }

  private static void deal(long sku, int cap, int perUser) {
    UUID publicId = Ids.newUuidV7();
    repo.insertDeal(publicId, "Flash", NOW.minusSeconds(60), NOW.plusSeconds(3600), user());
    repo.insertItem(repo.window(publicId).orElseThrow().id(), sku, DEAL_PRICE, cap, perUser);
  }

  private static int[] soldAndReserved(long sku) {
    return jdbc.sql("SELECT sold_qty, reserved_qty FROM time_deal_item WHERE sku_id = :s")
        .param("s", sku)
        .query((rs, n) -> new int[] {rs.getInt(1), rs.getInt(2)})
        .single();
  }
}
