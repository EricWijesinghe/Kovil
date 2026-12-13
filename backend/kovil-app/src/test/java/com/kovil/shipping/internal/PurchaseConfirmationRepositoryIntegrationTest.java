package com.kovil.shipping.internal;

import static org.assertj.core.api.Assertions.assertThat;

import com.kovil.testing.PostgresIntegrationTest;
import java.sql.Timestamp;
import java.time.Duration;
import java.time.Instant;
import java.util.UUID;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.jdbc.datasource.DriverManagerDataSource;

/** Needs Docker (CI). One status guard means each seller order confirms exactly once. */
class PurchaseConfirmationRepositoryIntegrationTest extends PostgresIntegrationTest {

  private static final Instant NOW = Instant.parse("2027-03-20T01:00:00Z");

  private static JdbcClient jdbc;
  private static ShipmentRepository repo;

  @BeforeAll
  static void migrateAndWire() {
    Flyway.configure()
        .dataSource(POSTGRES.getJdbcUrl(), POSTGRES.getUsername(), POSTGRES.getPassword())
        .locations("classpath:db/migration")
        .load()
        .migrate();
    jdbc =
        JdbcClient.create(
            new DriverManagerDataSource(
                POSTGRES.getJdbcUrl(), POSTGRES.getUsername(), POSTGRES.getPassword()));
    repo = new ShipmentRepository(jdbc);
  }

  @Test
  void buyerConfirmTouchesOnlyThatOrderAndRepeatIsNoop() {
    long buyer = newUser();
    long seller = newUser();
    UUID mine = order(buyer, seller, NOW.minus(Duration.ofDays(1)));
    UUID other = order(buyer, seller, NOW.minus(Duration.ofDays(1)));

    assertThat(repo.confirmDelivered(mine, null, NOW, 100)).hasSize(1);
    assertThat(repo.confirmDelivered(mine, null, NOW, 100)).isEmpty();
    assertThat(repo.hasConfirmed(mine)).isTrue();
    assertThat(statusOf(other)).isEqualTo("DELIVERED");
  }

  @Test
  void autoRunConfirmsOnlyDeliveriesPastCutoff() {
    long buyer = newUser();
    long seller = newUser();
    UUID old = order(buyer, seller, NOW.minus(Duration.ofDays(10)));
    UUID recent = order(buyer, seller, NOW.minus(Duration.ofDays(1)));

    Instant cutoff = NOW.minus(Duration.ofDays(7));
    assertThat(repo.confirmDelivered(null, cutoff, NOW, 100)).hasSize(1);
    assertThat(statusOf(old)).isEqualTo("PURCHASE_CONFIRMED");
    assertThat(statusOf(recent)).isEqualTo("DELIVERED");
    assertThat(repo.confirmDelivered(null, cutoff, NOW, 100)).isEmpty();
  }

  @Test
  void autoRunHoldsDeliveryWithoutPickupUntilStaffRelease() {
    long buyer = newUser();
    long seller = newUser();
    UUID held = order(buyer, seller, NOW.minus(Duration.ofDays(10)));
    UUID collected = order(buyer, seller, NOW.minus(Duration.ofDays(10)));
    shipment(held, false);
    shipment(collected, true);
    Instant cutoff = NOW.minus(Duration.ofDays(7));

    repo.confirmDelivered(null, cutoff, NOW, 100);

    assertThat(statusOf(held)).isEqualTo("DELIVERED");
    assertThat(statusOf(collected)).isEqualTo("PURCHASE_CONFIRMED");

    jdbc.sql(
            "UPDATE seller_orders SET collection_hold_released_at = now(),"
                + " collection_hold_note = 'courier receipt' WHERE order_id = :o")
        .param("o", held)
        .update();
    repo.confirmDelivered(null, cutoff, NOW, 100);

    assertThat(statusOf(held)).isEqualTo("PURCHASE_CONFIRMED");
  }

  @Test
  void buyerMayConfirmAHeldDeliveryThemselves() {
    long buyer = newUser();
    long seller = newUser();
    UUID held = order(buyer, seller, NOW.minus(Duration.ofDays(1)));
    shipment(held, false);

    assertThat(repo.confirmDelivered(held, null, NOW, 100)).hasSize(1);
  }

  private static void shipment(UUID orderId, boolean collected) {
    UUID shipmentId = UUID.randomUUID();
    jdbc.sql(
            """
            INSERT INTO shipment (id, seller_order_id, carrier_code, tracking_no, status, delivered_at)
            SELECT :id, so.id, 'CJ_LOGISTICS', :no, 'DELIVERED', so.delivered_at
              FROM seller_orders so WHERE so.order_id = :o
            """)
        .param("id", shipmentId)
        .param("no", "IT" + Math.floorMod(System.nanoTime(), 1_000_000_000L))
        .param("o", orderId)
        .update();
    if (collected) {
      jdbc.sql(
              "INSERT INTO shipment_event (shipment_id, occurred_at, status)"
                  + " VALUES (:id, now(), 'IN_TRANSIT')")
          .param("id", shipmentId)
          .update();
    }
  }

  private String statusOf(UUID orderId) {
    return jdbc.sql("SELECT status FROM seller_orders WHERE order_id = :o")
        .param("o", orderId)
        .query(String.class)
        .single();
  }

  private static UUID order(long buyer, long seller, Instant deliveredAt) {
    UUID orderId = UUID.randomUUID();
    jdbc.sql(
            """
            INSERT INTO orders (id, order_no, buyer_id, address_id, status, items_krw, total_krw,
                                reservation_expires_at)
            VALUES (:id, :no, :buyer, :addr, 'DELIVERED', 1000, 1000, now())
            """)
        .param("id", orderId)
        .param("no", "IT-" + orderId)
        .param("buyer", buyer)
        .param("addr", UUID.randomUUID())
        .update();
    jdbc.sql(
            """
            INSERT INTO seller_orders (id, order_id, seller_id, status, subtotal_krw, fee_krw,
                                       payable_krw, delivered_at)
            VALUES (:id, :o, :seller, 'DELIVERED', 1000, 0, 1000, :at)
            """)
        .param("id", UUID.randomUUID())
        .param("o", orderId)
        .param("seller", seller)
        .param("at", Timestamp.from(deliveredAt))
        .update();
    return orderId;
  }

  private static long newUser() {
    return jdbc.sql("INSERT INTO users (phone) VALUES (:p) RETURNING id")
        .param("p", "+8210" + System.nanoTime() % 100_000_000L)
        .query(Long.class)
        .single();
  }
}
