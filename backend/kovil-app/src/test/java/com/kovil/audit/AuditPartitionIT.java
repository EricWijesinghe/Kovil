package com.kovil.audit;

import static org.assertj.core.api.Assertions.assertThat;

import com.kovil.shared.security.Role;
import com.kovil.testing.PostgresIntegrationTest;
import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.UUID;
import org.flywaydb.core.Flyway;
import org.flywaydb.core.api.MigrationVersion;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.jdbc.datasource.DataSourceTransactionManager;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * Needs Docker (CI). Each test runs in its own schema so V45 can be replayed over legacy rows
 * without touching the shared schema used by other integration tests.
 */
class AuditPartitionIT extends PostgresIntegrationTest {

  private static final DateTimeFormatter MONTH = DateTimeFormatter.ofPattern("yyyyMM");

  @Test
  void v45CopiesLegacyRowsIntoMonthlyPartitionsWithChainIntact() {
    String schema = newSchema();
    migrate(schema, MigrationVersion.fromVersion("44"));
    JdbcClient jdbc = clientFor(schema);
    AuditRepository repository = new AuditRepository(jdbc);
    TransactionTemplate tx =
        new TransactionTemplate(new DataSourceTransactionManager(dataSource(schema)));
    AuditWriter writer = new AuditWriter(repository, Clock.systemUTC());
    for (int i = 0; i < 3; i++) {
      String action = "legacy." + i;
      tx.executeWithoutResult(
          s ->
              writer.append(
                  new AuditEvent(null, Role.DEVELOPER, action, "t", "x", null, null, "{}")));
    }

    migrate(schema, null);

    assertThat(AuditChainVerifier.firstBrokenSeq(repository.chain())).isEmpty();
    assertThat(repository.chain()).hasSize(3);
    assertThat(tableExists(jdbc, "audit_log_legacy")).isZero();
    assertThat(tableExists(jdbc, "audit_log_" + MONTH.format(now()))).isOne();
    assertThat(tableExists(jdbc, "audit_log_" + MONTH.format(now().plusMonths(2)))).isOne();
    String landed =
        jdbc.sql("SELECT tableoid::regclass::text FROM audit_log WHERE seq = 3")
            .query(String.class)
            .single();
    assertThat(landed).endsWith("audit_log_" + MONTH.format(now()));
  }

  @Test
  void partitionJobIsIdempotentAndCreatesAheadMonths() {
    String schema = newSchema();
    migrate(schema, null);
    AuditRepository repository = new AuditRepository(clientFor(schema));
    AuditPartitionJob job = new AuditPartitionJob(repository);

    job.ensurePartitions();
    job.ensurePartitions();

    for (int m = 0; m <= AuditPartitionJob.MONTHS_AHEAD; m++) {
      assertThat(tableExists(clientFor(schema), "audit_log_" + MONTH.format(now().plusMonths(m))))
          .isOne();
    }
  }

  private static LocalDate now() {
    return LocalDate.now(ZoneOffset.UTC);
  }

  private static String newSchema() {
    return "audit_" + UUID.randomUUID().toString().replace("-", "");
  }

  private static String url(String schema) {
    String base = POSTGRES.getJdbcUrl();
    return base + (base.contains("?") ? "&" : "?") + "currentSchema=" + schema;
  }

  private static DriverManagerDataSource dataSource(String schema) {
    return new DriverManagerDataSource(url(schema), POSTGRES.getUsername(), POSTGRES.getPassword());
  }

  private static JdbcClient clientFor(String schema) {
    return JdbcClient.create(dataSource(schema));
  }

  private static void migrate(String schema, MigrationVersion target) {
    Flyway.configure()
        .dataSource(POSTGRES.getJdbcUrl(), POSTGRES.getUsername(), POSTGRES.getPassword())
        .schemas(schema)
        .createSchemas(true)
        .locations("classpath:db/migration")
        .target(target == null ? MigrationVersion.LATEST : target)
        .load()
        .migrate();
  }

  private static long tableExists(JdbcClient jdbc, String name) {
    return jdbc.sql(
            "SELECT count(*) FROM pg_tables WHERE schemaname = current_schema() AND tablename = :n")
        .param("n", name)
        .query(Long.class)
        .single();
  }
}
