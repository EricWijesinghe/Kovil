package com.kovil.order.internal;

import static org.assertj.core.api.Assertions.assertThat;

import com.kovil.testing.PostgresIntegrationTest;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;
import javax.sql.DataSource;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.jdbc.datasource.DriverManagerDataSource;

/** The dispatch-deadline claim under real SQL: each overdue unshipped group is flagged once. */
class ShipDelayRepositoryIT extends PostgresIntegrationTest {

  private static final Instant NOW = Instant.parse("2026-12-09T03:00:00Z");
  private static final Instant CUTOFF = NOW.minus(Duration.ofDays(2));
  private static JdbcClient jdbc;
  private static OrderRepository repo;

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
    repo = new OrderRepository(jdbc);
  }

  @Test
  void claimsOverdueUnshippedGroupsOnceAndSkipsFreshOrShippedOnes() {
    UUID overdue = sellerOrder("PAID", CUTOFF.minus(Duration.ofHours(1)));
    UUID fresh = sellerOrder("PAID", CUTOFF.plus(Duration.ofHours(1)));
    UUID shipped = sellerOrder("SHIPPED", CUTOFF.minus(Duration.ofHours(1)));

    List<OrderRepository.DelayedGroup> first =
        repo.claimShipDelays(CUTOFF, NOW, 100, paidAt -> true);
    List<OrderRepository.DelayedGroup> second =
        repo.claimShipDelays(CUTOFF, NOW, 100, paidAt -> true);

    assertThat(first).extracting(OrderRepository.DelayedGroup::sellerOrderId).contains(overdue);
    assertThat(second)
        .extracting(OrderRepository.DelayedGroup::sellerOrderId)
        .doesNotContain(overdue);
    assertThat(flagged(fresh)).isFalse();
    assertThat(flagged(shipped)).isFalse();
    assertThat(flagged(overdue)).isTrue();
  }

  /** One order with one seller group; paid at {@code paidAt}. Returns the seller group id. */
  private static UUID sellerOrder(String status, Instant paidAt) {
    UUID orderId = UUID.randomUUID();
    UUID sellerOrderId = UUID.randomUUID();
    long buyer = user();
    jdbc.sql(
            """
            INSERT INTO orders (id, order_no, buyer_id, address_id, status, items_krw, total_krw,
                                reservation_expires_at, paid_at)
            VALUES (:id, :no, :b, :addr, 'PAID', 20000, 20000, now() + interval '1 day', :paid)
            """)
        .param("id", orderId)
        .param("no", "ORD-" + orderId)
        .param("b", buyer)
        .param("addr", UUID.randomUUID())
        .param("paid", java.sql.Timestamp.from(paidAt))
        .update();
    jdbc.sql(
            """
            INSERT INTO seller_orders (id, order_id, seller_id, status, subtotal_krw, payable_krw)
            VALUES (:id, :o, :s, :st, 20000, 20000)
            """)
        .param("id", sellerOrderId)
        .param("o", orderId)
        .param("s", user())
        .param("st", status)
        .update();
    return sellerOrderId;
  }

  private static boolean flagged(UUID sellerOrderId) {
    return jdbc.sql("SELECT ship_delay_notified_at IS NOT NULL FROM seller_orders WHERE id = :id")
        .param("id", sellerOrderId)
        .query(Boolean.class)
        .single();
  }

  private static long user() {
    return jdbc.sql("INSERT INTO users (phone, role) VALUES (:p, 'CUSTOMER') RETURNING id")
        .param(
            "p", "+8210" + String.format("%08d", ThreadLocalRandom.current().nextInt(100_000_000)))
        .query(Long.class)
        .single();
  }
}
