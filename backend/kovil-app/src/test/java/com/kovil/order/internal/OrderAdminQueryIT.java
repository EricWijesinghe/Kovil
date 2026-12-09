package com.kovil.order.internal;

import static org.assertj.core.api.Assertions.assertThat;

import com.kovil.order.api.OrderDtos.AdminOrderItem;
import com.kovil.testing.PostgresIntegrationTest;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicLong;
import javax.sql.DataSource;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.jdbc.datasource.DriverManagerDataSource;

/** Staff order search by member, the order lookup, and the status history read from timestamps. */
class OrderAdminQueryIT extends PostgresIntegrationTest {

  private static final AtomicLong PHONE_SEQ = new AtomicLong();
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
  void memberSearchReturnsOnlyThatBuyersOrders() {
    Map<String, Object> buyerA = insertUser();
    Map<String, Object> buyerB = insertUser();
    UUID orderA = insertOrder((Long) buyerA.get("id"), "PAID", Instant.now(), null);
    insertOrder((Long) buyerB.get("id"), "PAID", Instant.now(), null);

    List<AdminOrderItem> rows =
        repo.adminPage(null, null, null, null, (UUID) buyerA.get("public_id"), null, 20);

    assertThat(rows).extracting(AdminOrderItem::id).containsExactly(orderA);
    assertThat(rows.get(0).buyerId()).isEqualTo(buyerA.get("public_id"));
  }

  @Test
  void adminOrderIsFoundByIdAndAbsentForUnknownId() {
    Map<String, Object> buyer = insertUser();
    UUID order = insertOrder((Long) buyer.get("id"), "PAID", Instant.now(), null);

    assertThat(repo.adminOrder(order)).isPresent();
    assertThat(repo.adminOrder(UUID.randomUUID())).isEmpty();
  }

  @Test
  void historyListsPaidShippedAndCancelledInTimeOrder() {
    Map<String, Object> buyer = insertUser();
    Instant paid = Instant.parse("2026-12-01T01:00:00Z");
    Instant shipped = Instant.parse("2026-12-02T01:00:00Z");
    Instant cancelled = Instant.parse("2026-12-03T01:00:00Z");
    UUID order = insertOrder((Long) buyer.get("id"), "CANCELLED", paid, cancelled);
    insertSellerOrder(order, shipped);

    List<String> statuses =
        repo.historyRows(order).stream().map(OrderRows.HistoryRow::status).toList();

    assertThat(statuses).containsExactly("PAID", "SHIPPED", "CANCELLED");
  }

  private static Map<String, Object> insertUser() {
    return jdbc.sql("INSERT INTO users (phone) VALUES (:p) RETURNING id, public_id")
        .param("p", String.format("+82109%08d", PHONE_SEQ.incrementAndGet()))
        .query(
            (rs, n) ->
                Map.<String, Object>of(
                    "id", rs.getLong("id"), "public_id", rs.getObject("public_id", UUID.class)))
        .single();
  }

  private static UUID insertOrder(long buyer, String status, Instant paidAt, Instant cancelledAt) {
    UUID id = UUID.randomUUID();
    jdbc.sql(
            """
            INSERT INTO orders (id, order_no, buyer_id, address_id, status, items_krw, discount_krw,
                shipping_krw, total_krw, reservation_expires_at, paid_at, cancelled_at)
            VALUES (:id, :no, :buyer, :addr, :status, 10000, 0, 0, 10000, now() + interval '1 day',
                :paid, :cancelled)
            """)
        .param("id", id)
        .param("no", "KV-" + id)
        .param("buyer", buyer)
        .param("addr", UUID.randomUUID())
        .param("status", status)
        .param("paid", paidAt == null ? null : java.sql.Timestamp.from(paidAt))
        .param("cancelled", cancelledAt == null ? null : java.sql.Timestamp.from(cancelledAt))
        .update();
    return id;
  }

  private static void insertSellerOrder(UUID order, Instant shippedAt) {
    long seller =
        jdbc.sql("INSERT INTO users (phone) VALUES (:p) RETURNING id")
            .param("p", String.format("+82110%08d", PHONE_SEQ.incrementAndGet()))
            .query(Long.class)
            .single();
    jdbc.sql(
            """
            INSERT INTO seller_orders (id, order_id, seller_id, status, subtotal_krw, payable_krw, shipped_at)
            VALUES (:id, :order, :seller, 'SHIPPED', 10000, 10000, :shipped)
            """)
        .param("id", UUID.randomUUID())
        .param("order", order)
        .param("seller", seller)
        .param("shipped", java.sql.Timestamp.from(shippedAt))
        .update();
  }
}
