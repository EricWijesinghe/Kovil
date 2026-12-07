package com.kovil.timedeal.internal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.kovil.shared.id.Ids;
import com.kovil.shared.web.ApiException;
import com.kovil.shared.web.ErrorCode;
import com.kovil.testing.PostgresIntegrationTest;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import javax.sql.DataSource;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.jdbc.datasource.DriverManagerDataSource;

/** Cap and per-user limit under real SQL: reserve, release and confirm round trips. */
class TimeDealReservationIT extends PostgresIntegrationTest {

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
  void capNeverOversellsAndReleaseReturnsQuota() {
    long sku = sku();
    deal(sku, 2, 5);
    long first = user();
    long second = user();

    deals.reserve(Ids.newUuidV7(), first, Map.of(sku, 2));
    UUID secondOrder = Ids.newUuidV7();
    assertThatThrownBy(() -> deals.reserve(secondOrder, second, Map.of(sku, 1)))
        .isInstanceOfSatisfying(
            ApiException.class,
            e -> assertThat(e.code()).isEqualTo(ErrorCode.TIME_DEAL_UNAVAILABLE));
    assertThat(deals.activeDealPrices(second, List.of(sku))).isEmpty();

    UUID firstOrder = orderOf(first);
    deals.release(firstOrder);
    assertThat(deals.activeDealPrices(second, List.of(sku))).containsEntry(sku, DEAL_PRICE);
  }

  @Test
  void perUserLimitStopsRepeatBuys() {
    long sku = sku();
    deal(sku, 10, 1);
    long buyer = user();
    deals.reserve(Ids.newUuidV7(), buyer, Map.of(sku, 1));

    // Past the limit the buyer gets no deal price, and a direct reserve is refused with no change.
    assertThat(deals.activeDealPrices(buyer, List.of(sku))).isEmpty();
    assertThatThrownBy(() -> deals.reserve(Ids.newUuidV7(), buyer, Map.of(sku, 1)))
        .isInstanceOfSatisfying(
            ApiException.class,
            e -> assertThat(e.code()).isEqualTo(ErrorCode.TIME_DEAL_UNAVAILABLE));
    assertThat(soldAndReserved(sku)).containsExactly(0, 1);
  }

  @Test
  void oneLineOverPerUserLimitIsRejected() {
    long sku = sku();
    deal(sku, 10, 1);
    assertThatThrownBy(() -> deals.reserve(Ids.newUuidV7(), user(), Map.of(sku, 2)))
        .isInstanceOfSatisfying(
            ApiException.class,
            e -> assertThat(e.code()).isEqualTo(ErrorCode.TIME_DEAL_LIMIT_EXCEEDED));
  }

  @Test
  void confirmKeepsUnitsCountedAgainstCap() {
    long sku = sku();
    deal(sku, 1, 1);
    long buyer = user();
    UUID order = Ids.newUuidV7();
    deals.reserve(order, buyer, Map.of(sku, 1));

    deals.confirm(order);
    deals.confirm(order);

    assertThat(soldAndReserved(sku)).containsExactly(1, 0);
    assertThat(deals.activeDealPrices(user(), List.of(sku))).isEmpty();
  }

  @Test
  void paidUnitsReturnToStockAndQuotaOnCancelAndOnLineReturn() {
    long sku = sku();
    deal(sku, 2, 1);
    long buyer = user();
    UUID cancelled = Ids.newUuidV7();
    deals.reserve(cancelled, buyer, Map.of(sku, 1));
    deals.confirm(cancelled);
    assertThat(soldAndReserved(sku)).containsExactly(1, 0);
    assertThat(deals.activeDealPrices(buyer, List.of(sku))).isEmpty();

    deals.release(cancelled);

    assertThat(soldAndReserved(sku)).containsExactly(0, 0);
    assertThat(deals.activeDealPrices(buyer, List.of(sku))).containsEntry(sku, DEAL_PRICE);

    UUID returned = Ids.newUuidV7();
    deals.reserve(returned, buyer, Map.of(sku, 1));
    deals.confirm(returned);
    deals.releaseLine(returned, sku);

    assertThat(soldAndReserved(sku)).containsExactly(0, 0);
    assertThat(deals.activeDealPrices(buyer, List.of(sku))).containsEntry(sku, DEAL_PRICE);
  }

  private static UUID orderOf(long buyer) {
    return jdbc.sql(
            "SELECT order_id FROM time_deal_purchase WHERE buyer_id = :b AND status = 'RESERVED'")
        .param("b", buyer)
        .query(UUID.class)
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

  /** Live deal with one item. */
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
