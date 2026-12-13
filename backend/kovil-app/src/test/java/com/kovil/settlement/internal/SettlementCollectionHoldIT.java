package com.kovil.settlement.internal;

import static org.assertj.core.api.Assertions.assertThat;

import com.kovil.testing.PostgresIntegrationTest;
import java.sql.Timestamp;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.jdbc.datasource.DriverManagerDataSource;

/** Needs Docker (CI). BR-22: a delivery with no carrier pickup does not release the payable. */
class SettlementCollectionHoldIT extends PostgresIntegrationTest {

  private static final UUID FEE_POLICY_ID = UUID.fromString("0196a000-0000-7000-8000-000000000001");
  private static final Instant NOW = Instant.parse("2027-03-20T01:00:00Z");

  private static SettlementRepository repository;
  private static JdbcClient jdbc;

  @BeforeAll
  static void migrate() {
    Flyway.configure()
        .dataSource(POSTGRES.getJdbcUrl(), POSTGRES.getUsername(), POSTGRES.getPassword())
        .locations("classpath:db/migration")
        .load()
        .migrate();
    jdbc =
        JdbcClient.create(
            new DriverManagerDataSource(
                POSTGRES.getJdbcUrl(), POSTGRES.getUsername(), POSTGRES.getPassword()));
    repository = new SettlementRepository(jdbc);
  }

  @Test
  void heldDeliveryIsNotDueUntilReleased() {
    long seller = seedUser();
    UUID held = deliveredSellerOrder(seller, false);
    UUID collected = deliveredSellerOrder(seller, true);

    List<UUID> due = repository.dueIds(NOW, 1000);

    assertThat(due).contains(collected).doesNotContain(held);

    jdbc.sql("UPDATE seller_orders SET collection_hold_released_at = now() WHERE id = :id")
        .param("id", held)
        .update();
    assertThat(repository.dueIds(NOW, 1000)).contains(held, collected);
  }

  @Test
  void buyerConfirmedOrderIsNeverHeld() {
    long seller = seedUser();
    UUID confirmed = deliveredSellerOrder(seller, false);
    jdbc.sql("UPDATE seller_orders SET status = 'PURCHASE_CONFIRMED' WHERE id = :id")
        .param("id", confirmed)
        .update();

    assertThat(repository.dueIds(NOW, 1000)).contains(confirmed);
  }

  private static UUID deliveredSellerOrder(long seller, boolean collected) {
    UUID orderId = UUID.randomUUID();
    UUID sellerOrderId = UUID.randomUUID();
    Instant deliveredAt = NOW.minus(Duration.ofDays(10));
    jdbc.sql(
            """
            INSERT INTO orders (id, order_no, buyer_id, address_id, status, items_krw, total_krw,
                                reservation_expires_at)
            VALUES (:id, :no, :buyer, :addr, 'DELIVERED', 1000, 1000, now())
            """)
        .param("id", orderId)
        .param("no", "IT-" + orderId)
        .param("buyer", seedUser())
        .param("addr", UUID.randomUUID())
        .update();
    jdbc.sql(
            """
            INSERT INTO seller_orders (id, order_id, seller_id, status, subtotal_krw, fee_krw,
                                       payable_krw, delivered_at)
            VALUES (:id, :o, :seller, 'DELIVERED', 1000, 0, 1000, :at)
            """)
        .param("id", sellerOrderId)
        .param("o", orderId)
        .param("seller", seller)
        .param("at", Timestamp.from(deliveredAt))
        .update();
    UUID shipmentId = UUID.randomUUID();
    jdbc.sql(
            """
            INSERT INTO shipment (id, seller_order_id, carrier_code, tracking_no, status, delivered_at)
            VALUES (:id, :so, 'CJ_LOGISTICS', :no, 'DELIVERED', :at)
            """)
        .param("id", shipmentId)
        .param("so", sellerOrderId)
        .param("no", "IT" + Math.floorMod(System.nanoTime(), 1_000_000_000L))
        .param("at", Timestamp.from(deliveredAt))
        .update();
    if (collected) {
      jdbc.sql(
              "INSERT INTO shipment_event (shipment_id, occurred_at, status)"
                  + " VALUES (:id, :at, 'IN_TRANSIT')")
          .param("id", shipmentId)
          .param("at", Timestamp.from(deliveredAt.minus(Duration.ofDays(1))))
          .update();
    }
    jdbc.sql(
            """
            INSERT INTO seller_settlement (seller_order_id, order_id, seller_id, fee_policy_id,
                gross_krw, commission_krw, pg_fee_krw, payable_krw, release_at)
            VALUES (:so, :o, :seller, :fee, 1000, 60, 40, 900, :release)
            """)
        .param("so", sellerOrderId)
        .param("o", orderId)
        .param("seller", seller)
        .param("fee", FEE_POLICY_ID)
        .param("release", Timestamp.from(deliveredAt.plus(Duration.ofDays(7))))
        .update();
    return sellerOrderId;
  }

  private static long seedUser() {
    return jdbc.sql("INSERT INTO users (phone) VALUES (:p) RETURNING id")
        .param("p", "+82" + UUID.randomUUID().toString().replace("-", "").substring(0, 9))
        .query(Long.class)
        .single();
  }
}
