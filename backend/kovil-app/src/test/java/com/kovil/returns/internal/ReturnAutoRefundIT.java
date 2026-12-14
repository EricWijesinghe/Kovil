package com.kovil.returns.internal;

import static org.assertj.core.api.Assertions.assertThat;

import com.kovil.returns.api.ReturnStatus;
import com.kovil.testing.PostgresIntegrationTest;
import com.kovil.testsupport.ReturnSeed;
import java.time.Instant;
import java.util.UUID;
import javax.sql.DataSource;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.jdbc.datasource.DriverManagerDataSource;

/** BR-30 SQL on real Postgres: arrival stamp, due scan, lock-by-id and the order number. */
class ReturnAutoRefundIT extends PostgresIntegrationTest {

  private static JdbcClient jdbc;
  private static ReturnRepository repo;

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
    repo = new ReturnRepository(jdbc);
  }

  @Test
  void receiveStampsArrivalAndTheScanFindsOnlyUndecidedReturnsBeforeTheCutoff() {
    // Arrange
    ReturnSeed seed = ReturnSeed.order(jdbc);
    UUID early = seed.returnRequest("RETURN", "PICKUP_SCHEDULED");
    UUID late = seed.returnRequest("RETURN", "PICKUP_SCHEDULED");
    UUID exchange = seed.returnRequest("EXCHANGE", "PICKUP_SCHEDULED");
    Instant t0 = Instant.parse("2027-03-01T01:00:00Z");

    // Act
    repo.markReceived(early, t0);
    repo.markReceived(late, t0.plusSeconds(86_400 * 10L));
    repo.markReceived(exchange, t0);

    // Assert
    ReturnRow row = repo.lockById(early).orElseThrow();
    assertThat(row.status()).isEqualTo(ReturnStatus.RECEIVED);
    assertThat(row.receivedAt()).isEqualTo(t0);
    assertThat(repo.receivedReturnsArrivedBefore(t0.plusSeconds(60), null, 100))
        .extracting(ReturnRepository.Arrival::id)
        .contains(early)
        .doesNotContain(late, exchange);
    assertThat(repo.orderNo(seed.orderId())).contains(seed.orderNo());
    assertThat(
            repo.receivedReturnsArrivedBefore(
                t0.plusSeconds(60), new ReturnRepository.Arrival(early, t0), 100))
        .extracting(ReturnRepository.Arrival::id)
        .doesNotContain(early);
  }

  @Test
  void markReceivedDoesNotRewindADecidedReturn() {
    ReturnSeed seed = ReturnSeed.order(jdbc);
    UUID done = seed.returnRequest("RETURN", "COMPLETED");

    repo.markReceived(done, Instant.parse("2027-03-01T01:00:00Z"));

    ReturnRow row = repo.lockById(done).orElseThrow();
    assertThat(row.status()).isEqualTo(ReturnStatus.COMPLETED);
    assertThat(row.receivedAt()).isNull();
  }
}
