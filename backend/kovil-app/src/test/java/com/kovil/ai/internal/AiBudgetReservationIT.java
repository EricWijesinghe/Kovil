package com.kovil.ai.internal;

import static org.assertj.core.api.Assertions.assertThat;

import com.kovil.ai.api.AiFeature;
import com.kovil.testing.PostgresIntegrationTest;
import java.time.LocalDate;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.jdbc.datasource.DriverManagerDataSource;

class AiBudgetReservationIT extends PostgresIntegrationTest {

  private static final LocalDate MONTH = LocalDate.of(2026, 1, 1);
  private static final long CAP = 10_000L;
  private static final long UNCAPPED = AiUsageRepository.UNCAPPED;
  private static final int CONCURRENT_CALLERS = 40;

  private static AiUsageRepository usage;

  @BeforeAll
  static void migrate() {
    Flyway.configure()
        .dataSource(POSTGRES.getJdbcUrl(), POSTGRES.getUsername(), POSTGRES.getPassword())
        .locations("classpath:db/migration")
        .load()
        .migrate();
    JdbcClient jdbc =
        JdbcClient.create(
            new DriverManagerDataSource(
                POSTGRES.getJdbcUrl(), POSTGRES.getUsername(), POSTGRES.getPassword()));
    usage = new AiUsageRepository(jdbc);
  }

  @Test
  void concurrentReservationsNeverExceedTheCap() throws Exception {
    long reserve = 1_000L;
    ExecutorService pool = Executors.newFixedThreadPool(8);
    List<Callable<Boolean>> calls =
        java.util.stream.IntStream.range(0, CONCURRENT_CALLERS)
            .mapToObj(
                i ->
                    (Callable<Boolean>)
                        () -> usage.tryReserve(MONTH, AiFeature.SEARCH, reserve, CAP, UNCAPPED))
            .toList();
    long granted =
        pool.invokeAll(calls).stream()
            .filter(
                f -> {
                  try {
                    return f.get();
                  } catch (Exception e) {
                    throw new IllegalStateException(e);
                  }
                })
            .count();
    pool.shutdown();

    assertThat(granted).isEqualTo(CAP / reserve);
  }

  @Test
  void settleReturnsUnusedReservationToTheBudget() {
    LocalDate month = LocalDate.of(2026, 2, 1);
    assertThat(usage.tryReserve(month, AiFeature.SEARCH, 4_000L, CAP, UNCAPPED)).isTrue();

    usage.settle(month, AiFeature.SEARCH, 4_000L, 250L);

    assertThat(usage.tryReserve(month, AiFeature.SEARCH, CAP - 250L, CAP, UNCAPPED)).isTrue();
    assertThat(usage.tryReserve(month, AiFeature.SEARCH, 1L, CAP, UNCAPPED)).isFalse();
  }
}
