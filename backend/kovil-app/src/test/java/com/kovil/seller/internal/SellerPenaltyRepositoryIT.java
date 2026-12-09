package com.kovil.seller.internal;

import static org.assertj.core.api.Assertions.assertThat;

import com.kovil.testing.PostgresIntegrationTest;
import java.math.BigDecimal;
import java.sql.Timestamp;
import java.time.Duration;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import javax.sql.DataSource;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.jdbc.datasource.DriverManagerDataSource;

/** Needs Docker (CI). Runs the sold-out window, warning ledger and notice SQL against Postgres. */
class SellerPenaltyRepositoryIT extends PostgresIntegrationTest {

  private static final Instant NOW = Instant.parse("2027-01-31T00:00:00Z");
  private static final Instant WINDOW = NOW.minus(Duration.ofDays(30));

  private static SellerPenaltyRepository repository;
  private static JdbcClient jdbc;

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
    repository = new SellerPenaltyRepository(jdbc);
  }

  @Test
  void soldOutRateCountsOnlyOrdersInsideTheWindow() {
    long buyer = seedUser();
    long seller = seedUser();
    seedOrder(buyer, seller, "SELLER_SOLD_OUT", NOW.minus(Duration.ofDays(2)));
    seedOrder(buyer, seller, "SELLER_SOLD_OUT", NOW.minus(Duration.ofDays(3)));
    seedOrder(buyer, seller, null, NOW.minus(Duration.ofDays(4)));
    seedOrder(buyer, seller, null, NOW.minus(Duration.ofDays(40)));

    assertThat(repository.soldOutRates(WINDOW))
        .filteredOn(r -> r.sellerId() == seller)
        .singleElement()
        .satisfies(
            r -> {
              assertThat(r.orders()).isEqualTo(3);
              assertThat(r.soldOut()).isEqualTo(2);
            });
  }

  @Test
  void warningsCountOnlyAfterTheLastExposureBlock() {
    long seller = seedUser();
    Instant earlier = NOW.minus(Duration.ofDays(20));
    repository.insertPenalty(seller, "SOLD_OUT_WARNING", earlier.minusSeconds(60), null);
    repository.insertPenalty(seller, "EXPOSURE_BLOCK", earlier, earlier.plus(Duration.ofDays(14)));
    repository.insertPenalty(seller, "SOLD_OUT_WARNING", NOW.minus(Duration.ofDays(1)), null);

    assertThat(repository.lastBlockAt(seller)).contains(earlier);
    assertThat(repository.countWarningsSince(seller, earlier)).isEqualTo(1);
    assertThat(repository.blockActive(seller, NOW)).isFalse();
    assertThat(repository.blockActive(seller, earlier.plusSeconds(1))).isTrue();
    assertThat(repository.history(seller, 10)).hasSize(3);
  }

  @Test
  void sellerWithoutBlocksHasNoLastBlock() {
    long seller = seedUser();
    assertThat(repository.lastBlockAt(seller)).isEqualTo(Optional.empty());
    assertThat(repository.warnedSince(seller, WINDOW)).isFalse();
  }

  @Test
  void commissionNoticeIsStoredAndListed() {
    UUID id = UUID.randomUUID();
    repository.insertNotice(
        id, "COMMISSION_CHANGE", new BigDecimal("12.50"), NOW.plus(Duration.ofDays(30)));

    assertThat(repository.notices(10))
        .anySatisfy(
            n -> {
              assertThat(n.id()).isEqualTo(id);
              assertThat(n.ratePercent()).isEqualByComparingTo("12.50");
            });
  }

  private static long seedUser() {
    return jdbc.sql("INSERT INTO users (phone) VALUES (:p) RETURNING id")
        .param("p", "+82" + UUID.randomUUID().toString().replace("-", "").substring(0, 9))
        .query(Long.class)
        .single();
  }

  /** A sold-out cancel carries cancel_reason and cancelled_at; a plain order has neither. */
  private static void seedOrder(long buyer, long seller, String cancelReason, Instant createdAt) {
    UUID orderId = UUID.randomUUID();
    boolean cancelled = cancelReason != null;
    jdbc.sql(
            """
            INSERT INTO orders (id, order_no, buyer_id, address_id, status, items_krw, total_krw,
              reservation_expires_at, cancel_reason, cancelled_at, created_at)
            VALUES (:id, :no, :buyer, :addr, :status, 1000, 1000, :expires, :reason, :cancelledAt,
              :createdAt)
            """)
        .param("id", orderId)
        .param("no", "KV-" + orderId)
        .param("buyer", buyer)
        .param("addr", UUID.randomUUID())
        .param("status", cancelled ? "CANCELLED" : "PAID")
        .param("expires", Timestamp.from(createdAt.plus(Duration.ofMinutes(30))))
        .param("reason", cancelReason)
        .param("cancelledAt", cancelled ? Timestamp.from(createdAt.plusSeconds(60)) : null)
        .param("createdAt", Timestamp.from(createdAt))
        .update();
    jdbc.sql(
            """
            INSERT INTO seller_orders (id, order_id, seller_id, status, subtotal_krw, payable_krw)
            VALUES (:id, :order, :seller, :status, 1000, 1000)
            """)
        .param("id", UUID.randomUUID())
        .param("order", orderId)
        .param("seller", seller)
        .param("status", cancelled ? "CANCELLED" : "PAID")
        .update();
  }
}
