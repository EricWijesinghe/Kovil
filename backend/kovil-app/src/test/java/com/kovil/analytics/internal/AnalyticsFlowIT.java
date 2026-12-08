package com.kovil.analytics.internal;

import static org.assertj.core.api.Assertions.assertThat;

import com.kovil.analytics.api.AnalyticsDtos.ClientEvent;
import com.kovil.analytics.api.AnalyticsDtos.IntakeBatch;
import com.kovil.testing.PostgresIntegrationTest;
import java.util.List;
import java.util.UUID;
import javax.sql.DataSource;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.jdbc.datasource.DriverManagerDataSource;

/** Needs Docker (CI). Partitions, consent gating, server dedupe, and MV refresh against V35. */
class AnalyticsFlowIT extends PostgresIntegrationTest {

  private static JdbcClient jdbc;
  private static AnalyticsService analytics;
  private static EventRepository events;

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
    events = new EventRepository(jdbc);
    analytics =
        new AnalyticsService(
            events, new KpiRepository(jdbc), new NationalityRepository(jdbc));
  }

  @Test
  void withoutConsentNothingIsStored() {
    long before = count();

    analytics.intake(
        new IntakeBatch(
            false, UUID.randomUUID(), null, List.of(new ClientEvent("PRODUCT_VIEW", 9L))));

    assertThat(count()).isEqualTo(before);
  }

  @Test
  void consentedViewIsStoredAsClientRow() {
    UUID anon = UUID.randomUUID();

    analytics.intake(
        new IntakeBatch(
            true, anon, UUID.randomUUID(), List.of(new ClientEvent("ADD_TO_CART", 9L))));

    Long rows =
        jdbc.sql("SELECT COUNT(*) FROM analytics_event WHERE anon_id = :anon AND source = 'CLIENT'")
            .param("anon", anon)
            .query(Long.class)
            .single();
    assertThat(rows).isEqualTo(1L);
  }

  @Test
  void serverRowIsDedupedPerOrderAndType() {
    UUID order = UUID.randomUUID();

    boolean first = events.insertServer(EventType.PURCHASE, order, 30_000L);
    boolean replay = events.insertServer(EventType.PURCHASE, order, 30_000L);

    assertThat(first).isTrue();
    assertThat(replay).isFalse();
  }

  @Test
  void currentMonthPartitionExistsAndJobsRun() {
    AnalyticsRefreshJob job = new AnalyticsRefreshJob(jdbc);

    job.ensurePartitions();
    job.refreshViews();

    Long partitions =
        jdbc.sql("SELECT COUNT(*) FROM pg_inherits WHERE inhparent = 'analytics_event'::regclass")
            .query(Long.class)
            .single();
    assertThat(partitions).isGreaterThanOrEqualTo(5L);
  }

  private static long count() {
    return jdbc.sql("SELECT COUNT(*) FROM analytics_event").query(Long.class).single();
  }
}
