package com.kovil.settlement.internal;

import static org.assertj.core.api.Assertions.assertThat;

import com.kovil.settlement.api.ReconBreakView;
import com.kovil.testing.PostgresIntegrationTest;
import java.time.LocalDate;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.jdbc.datasource.DriverManagerDataSource;

/** Needs Docker (CI). Checks the generated delta and that a RESOLVED break is never reopened. */
class ReconBreakIntegrationTest extends PostgresIntegrationTest {

  private static final String KIND = ReconBreakJob.KIND_PG_TOTAL;

  @BeforeAll
  static void migrate() {
    Flyway.configure()
        .dataSource(POSTGRES.getJdbcUrl(), POSTGRES.getUsername(), POSTGRES.getPassword())
        .locations("classpath:db/migration")
        .load()
        .migrate();
  }

  @Test
  void deltaIsProviderMinusLedger() {
    ReconBreakRepository repo = repository();
    LocalDate day = LocalDate.of(2026, 1, 3);

    repo.upsertOpen(day, KIND, 15_000L, 14_000L);

    ReconBreakView view =
        repo.list("OPEN", 10).stream()
            .filter(v -> v.businessDay().equals(day))
            .findFirst()
            .orElseThrow();
    assertThat(view.deltaKrw()).isEqualTo(-1_000L);
    assertThat(view.status()).isEqualTo("OPEN");
  }

  @Test
  void resolvedBreakIsNotReopenedByARerun() {
    ReconBreakRepository repo = repository();
    LocalDate day = LocalDate.of(2026, 1, 4);
    repo.upsertOpen(day, KIND, 100L, 90L);
    JdbcClient jdbc = jdbc();
    jdbc.sql(
            "UPDATE recon_break SET status = 'RESOLVED', resolved_at = now() WHERE business_day = :d")
        .param("d", java.sql.Date.valueOf(day))
        .update();

    repo.upsertOpen(day, KIND, 100L, 70L);

    assertThat(repo.list("OPEN", 50)).noneMatch(v -> v.businessDay().equals(day));
    assertThat(
            jdbc.sql("SELECT provider_krw FROM recon_break WHERE business_day = :d")
                .param("d", java.sql.Date.valueOf(day))
                .query(Long.class)
                .single())
        .isEqualTo(90L);
  }

  private static ReconBreakRepository repository() {
    return new ReconBreakRepository(jdbc());
  }

  private static JdbcClient jdbc() {
    return JdbcClient.create(
        new DriverManagerDataSource(
            POSTGRES.getJdbcUrl(), POSTGRES.getUsername(), POSTGRES.getPassword()));
  }
}
