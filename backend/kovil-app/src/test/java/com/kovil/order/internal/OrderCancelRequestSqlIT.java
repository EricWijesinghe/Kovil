package com.kovil.order.internal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.kovil.testing.PostgresIntegrationTest;
import java.util.Optional;
import java.util.UUID;
import javax.sql.DataSource;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.jdbc.datasource.DriverManagerDataSource;

/** C-47 cancel-request rows on real SQL: one open request per order, resolution and shipping. */
class OrderCancelRequestSqlIT extends PostgresIntegrationTest {

  private static JdbcClient jdbc;
  private static OrderRepository repo;
  private static long buyer;
  private static UUID orderId;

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
    repo = new OrderRepository(jdbc);
  }

  @BeforeEach
  void seedPreparingOrder() {
    buyer = user();
    orderId = UUID.randomUUID();
    jdbc.sql(
            """
            INSERT INTO orders (id, order_no, buyer_id, address_id, status, items_krw, discount_krw,
              total_krw, reservation_expires_at, paid_at)
            VALUES (:id, :no, :buyer, :addr, 'PREPARING', 30000, 0, 30000, now(), now())
            """)
        .param("id", orderId)
        .param("no", "CR-" + orderId)
        .param("buyer", buyer)
        .param("addr", UUID.randomUUID())
        .update();
  }

  @Test
  void insertedRequestIsOpenAndLatest() {
    repo.insertCancelRequest(UUID.randomUUID(), orderId, buyer, "WRONG_OPTION");

    assertThat(repo.lockOpenCancelRequest(orderId)).isPresent();
    assertThat(repo.latestCancelRequest(orderId))
        .hasValueSatisfying(
            r -> {
              assertThat(r.status()).isEqualTo("REQUESTED");
              assertThat(r.reasonCode()).isEqualTo("WRONG_OPTION");
              assertThat(r.respondedAt()).isNull();
            });
  }

  @Test
  void secondOpenRequestForSameOrderIsRejectedByIndex() {
    repo.insertCancelRequest(UUID.randomUUID(), orderId, buyer, "OTHER");

    assertThatThrownBy(() -> repo.insertCancelRequest(UUID.randomUUID(), orderId, buyer, "OTHER"))
        .isInstanceOf(DataIntegrityViolationException.class);
  }

  @Test
  void resolvedRequestStopsBeingOpenAndRecordsSellerAnswer() {
    UUID id = UUID.randomUUID();
    repo.insertCancelRequest(id, orderId, buyer, "OTHER");

    repo.resolveCancelRequest(id, "REJECTED", "SELLER_REJECTED");

    assertThat(repo.lockOpenCancelRequest(orderId)).isEmpty();
    assertThat(repo.latestCancelRequest(orderId))
        .hasValueSatisfying(
            r -> {
              assertThat(r.status()).isEqualTo("REJECTED");
              assertThat(r.responseReason()).isEqualTo("SELLER_REJECTED");
              assertThat(r.respondedAt()).isNotNull();
            });
  }

  @Test
  void shippingResolvesOpenRequestAsAlreadyShipped() {
    repo.insertCancelRequest(UUID.randomUUID(), orderId, buyer, "OTHER");

    repo.rejectOpenCancelRequests(orderId, "ALREADY_SHIPPED");

    assertThat(repo.latestCancelRequest(orderId))
        .hasValueSatisfying(r -> assertThat(r.responseReason()).isEqualTo("ALREADY_SHIPPED"));
  }

  @Test
  void noRequestMeansNoLatestRow() {
    assertThat(repo.latestCancelRequest(orderId)).isEqualTo(Optional.empty());
  }

  @Test
  void cancelledAtStaysEmptyUntilCancelled() {
    assertThat(repo.cancelledAt(orderId)).isEmpty();
  }

  private static long user() {
    return jdbc.sql("INSERT INTO users (phone) VALUES (:p) RETURNING id")
        .param("p", "+8210" + System.nanoTime() % 100_000_000L)
        .query(Long.class)
        .single();
  }
}
