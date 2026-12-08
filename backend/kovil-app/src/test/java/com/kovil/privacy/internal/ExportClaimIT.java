package com.kovil.privacy.internal;

import static org.assertj.core.api.Assertions.assertThat;

import com.kovil.privacy.internal.ExportRepository.ExportRow;
import com.kovil.shared.id.Ids;
import com.kovil.testing.PostgresIntegrationTest;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import javax.sql.DataSource;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.jdbc.datasource.DriverManagerDataSource;

/**
 * Two concurrent export workers must not claim the same PENDING row (T09-01). Needs Docker (CI).
 */
class ExportClaimIT extends PostgresIntegrationTest {

  private static final Instant NOW = Instant.parse("2026-12-07T00:00:00Z");
  private static final int ROWS = 10;

  private static JdbcClient jdbc;
  private static ExportRepository repo;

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
    repo = new ExportRepository(jdbc);
  }

  @BeforeEach
  void clearExports() {
    jdbc.sql("DELETE FROM personal_data_export").update();
  }

  @Test
  void concurrentClaimersGetDisjointRows() throws Exception {
    List<UUID> pending = new ArrayList<>();
    for (int i = 0; i < ROWS; i++) {
      pending.add(pendingExport());
    }
    CountDownLatch go = new CountDownLatch(1);
    Callable<List<UUID>> claimer =
        () -> {
          go.await();
          return repo.claimPending(NOW, NOW.plusSeconds(600), ROWS).stream()
              .map(ExportRow::id)
              .toList();
        };
    ExecutorService pool = Executors.newFixedThreadPool(2);
    try {
      Future<List<UUID>> first = pool.submit(claimer);
      Future<List<UUID>> second = pool.submit(claimer);
      go.countDown();

      List<UUID> claimed = new ArrayList<>(first.get());
      claimed.addAll(second.get());

      assertThat(claimed).doesNotHaveDuplicates();
      assertThat(claimed).containsExactlyInAnyOrderElementsOf(pending);
    } finally {
      pool.shutdownNow();
    }
  }

  @Test
  void leasedRowIsNotClaimedAgainUntilItExpires() {
    UUID id = pendingExport();

    assertThat(repo.claimPending(NOW, NOW.plusSeconds(600), 1)).hasSize(1);
    assertThat(repo.claimPending(NOW.plusSeconds(60), NOW.plusSeconds(660), 1)).isEmpty();
    assertThat(repo.claimPending(NOW.plusSeconds(601), NOW.plusSeconds(1201), 1))
        .extracting(ExportRow::id)
        .containsExactly(id);
  }

  private static UUID pendingExport() {
    long user =
        jdbc.sql("INSERT INTO users (phone) VALUES (:p) RETURNING id")
            .param("p", "+8210" + System.nanoTime() % 100_000_000L)
            .query(Long.class)
            .single();
    UUID id = Ids.newUuidV7();
    jdbc.sql(
            "INSERT INTO personal_data_export (id, user_id, status, requested_at)"
                + " VALUES (:id, :u, 'PENDING', :at)")
        .param("id", id)
        .param("u", user)
        .param("at", Timestamp.from(NOW))
        .update();
    return id;
  }
}
