package com.kovil.order.internal;

import static org.assertj.core.api.Assertions.assertThat;

import com.kovil.testing.PostgresIntegrationTest;
import com.kovil.testsupport.ReturnSeed;
import java.util.UUID;
import javax.sql.DataSource;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.jdbc.datasource.DriverManagerDataSource;

/** TG-B6 on real Postgres: full return refunds the group and the order; partial does not. */
class OrderReturnRollupIT extends PostgresIntegrationTest {

  private static JdbcClient jdbc;
  private static OrderRepository repo;
  private static OrderStatusRollup rollup;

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
    rollup = new OrderStatusRollup(repo);
  }

  @Test
  void partialReturnKeepsDeliveredAndTheLineShowsItsReturnedQty() {
    ReturnSeed seed = ReturnSeed.order(jdbc);
    UUID two = seed.newLine(2);
    UUID one = seed.newLine(1);
    seed.returnOn(two, "RETURN", "COMPLETED", 1);
    seed.returnOn(one, "RETURN", "COMPLETED", 1);

    rollup.syncAfterReturn(seed.orderId(), seed.sellerOrderId());

    assertThat(groupStatus(seed)).isEqualTo("DELIVERED");
    assertThat(orderStatus(seed)).isEqualTo("DELIVERED");
    assertThat(repo.lines(seed.orderId()))
        .filteredOn(l -> l.id().equals(one))
        .singleElement()
        .satisfies(l -> assertThat(l.returnedQty()).isEqualTo(1));
  }

  @Test
  void fullReturnRefundsTheGroupAndTheOrder() {
    ReturnSeed seed = ReturnSeed.order(jdbc);
    UUID two = seed.newLine(2);
    seed.returnOn(two, "RETURN", "COMPLETED", 1);
    seed.returnOn(two, "RETURN", "COMPLETED", 1);
    seed.returnOn(two, "RETURN", "REJECTED", 1);

    rollup.syncAfterReturn(seed.orderId(), seed.sellerOrderId());

    assertThat(groupStatus(seed)).isEqualTo("REFUNDED");
    assertThat(orderStatus(seed)).isEqualTo("REFUNDED");
  }

  @Test
  void exchangedOrFailedLinesDoNotCountAsReturned() {
    ReturnSeed seed = ReturnSeed.order(jdbc);
    UUID line = seed.newLine(1);
    seed.returnOn(line, "EXCHANGE", "COMPLETED", 1);
    seed.returnOn(line, "RETURN", "INSPECTION_FAILED", 1);

    assertThat(repo.sellerOrderFullyReturned(seed.sellerOrderId())).isFalse();
  }

  private static String groupStatus(ReturnSeed seed) {
    return jdbc.sql("SELECT status FROM seller_orders WHERE id = :id")
        .param("id", seed.sellerOrderId())
        .query(String.class)
        .single();
  }

  private static String orderStatus(ReturnSeed seed) {
    return jdbc.sql("SELECT status FROM orders WHERE id = :id")
        .param("id", seed.orderId())
        .query(String.class)
        .single();
  }
}
