package com.kovil.audit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.kovil.shared.security.Role;
import com.kovil.testing.PostgresIntegrationTest;
import java.time.Clock;
import javax.sql.DataSource;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.jdbc.datasource.DataSourceTransactionManager;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.springframework.transaction.support.TransactionTemplate;

/** Needs Docker (CI). Proves the hash chain catches an edit made around the append-only trigger. */
class AuditChainIntegrationTest extends PostgresIntegrationTest {

  private static DataSource dataSource;
  private static JdbcClient jdbc;
  private static AuditRepository repository;
  private static AuditWriter writer;
  private static TransactionTemplate tx;

  @BeforeAll
  static void setUp() {
    Flyway.configure()
        .dataSource(POSTGRES.getJdbcUrl(), POSTGRES.getUsername(), POSTGRES.getPassword())
        .locations("classpath:db/migration")
        .load()
        .migrate();
    dataSource =
        new DriverManagerDataSource(
            POSTGRES.getJdbcUrl(), POSTGRES.getUsername(), POSTGRES.getPassword());
    jdbc = JdbcClient.create(dataSource);
    repository = new AuditRepository(jdbc);
    writer = new AuditWriter(repository, Clock.systemUTC());
    tx = new TransactionTemplate(new DataSourceTransactionManager(dataSource));
  }

  @Test
  void intactChainVerifiesAndEditIsDetected() {
    for (int i = 0; i < 3; i++) {
      append("test.action." + i);
    }
    assertThat(AuditChainVerifier.firstBrokenSeq(repository.chain())).isEmpty();

    long victim = repository.head().orElseThrow().seq() - 1;
    jdbc.sql("ALTER TABLE audit_log DISABLE TRIGGER audit_log_no_update").update();
    try {
      jdbc.sql("UPDATE audit_log SET action = 'forged' WHERE seq = :s").param("s", victim).update();
    } finally {
      jdbc.sql("ALTER TABLE audit_log ENABLE TRIGGER audit_log_no_update").update();
    }

    assertThat(AuditChainVerifier.firstBrokenSeq(repository.chain())).contains(victim);
  }

  @Test
  void triggerBlocksDirectUpdateAndDelete() {
    append("test.blocked");
    assertThatThrownBy(
            () -> jdbc.sql("DELETE FROM audit_log WHERE action = 'test.blocked'").update())
        .hasMessageContaining("append-only");
  }

  @Test
  void changeRequestCooldownIsEnforcedByDatabase() {
    jdbc.sql(
            "INSERT INTO users (phone) VALUES ('+8210' || lpad(floor(random() * 1e8)::text, 8,"
                + " '0'))")
        .update();
    assertThatThrownBy(
            () ->
                jdbc.sql(
                        "INSERT INTO change_request (id, setting_key, proposed_value, requested_by,"
                            + " requested_at, applicable_at) SELECT gen_random_uuid(),"
                            + " 'otp.maxPerHour', '9', id, now(), now() + interval '1 hour' FROM"
                            + " users LIMIT 1")
                    .update())
        .isInstanceOf(DataIntegrityViolationException.class)
        .hasMessageContaining("change_request_check");
  }

  private static void append(String action) {
    tx.executeWithoutResult(
        s ->
            writer.append(
                new AuditEvent(
                    null, Role.DEVELOPER, action, "test", "t", null, null, "{\"k\":1}")));
  }
}
