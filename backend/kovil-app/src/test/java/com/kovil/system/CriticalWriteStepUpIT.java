package com.kovil.system;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;

import com.kovil.audit.AuditRepository;
import com.kovil.audit.AuditWriter;
import com.kovil.shared.error.ProblemException;
import com.kovil.shared.security.Actor;
import com.kovil.shared.security.Role;
import com.kovil.shared.security.StepUpVerifier;
import com.kovil.system.live.ConfigEpoch;
import com.kovil.system.registry.SettingRegistry;
import com.kovil.testing.PostgresIntegrationTest;
import java.time.Clock;
import java.util.Set;
import javax.sql.DataSource;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.jdbc.datasource.DataSourceTransactionManager;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.springframework.mock.env.MockEnvironment;
import org.springframework.transaction.support.TransactionTemplate;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

/** Needs Docker (CI). A critical write is refused for ADMIN and for DEVELOPER without step-up. */
class CriticalWriteStepUpIT extends PostgresIntegrationTest {

  private static final String CRITICAL_KEY = "otp.maxPerHour";
  private static final ObjectMapper MAPPER = new ObjectMapper();
  private static final StepUpVerifier FRESH = (actor, token) -> true;
  private static final StepUpVerifier STALE = (actor, token) -> false;

  private static JdbcClient jdbc;
  private static TransactionTemplate tx;
  private static AuditRepository auditRepository;
  private static AuditWriter writer;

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
    tx = new TransactionTemplate(new DataSourceTransactionManager(ds));
    auditRepository = new AuditRepository(jdbc);
    writer = new AuditWriter(auditRepository, Clock.systemUTC());
  }

  @Test
  void adminCannotRequestCriticalChangeEvenWithStepUp() {
    long before = changeRequestCount();
    assertThatThrownBy(() -> request(new Actor(1L, Set.of(Role.ADMIN)), FRESH))
        .isInstanceOfSatisfying(
            ProblemException.class,
            e -> assertThat(e.getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN));
    assertThat(changeRequestCount()).isEqualTo(before);
  }

  @Test
  void developerWithoutStepUpGets412AndNoRequestRow() {
    long before = changeRequestCount();
    assertThatThrownBy(() -> request(new Actor(1L, Set.of(Role.DEVELOPER)), STALE))
        .isInstanceOfSatisfying(
            ProblemException.class,
            e -> assertThat(e.getStatusCode()).isEqualTo(HttpStatus.PRECONDITION_FAILED));
    assertThat(changeRequestCount()).isEqualTo(before);
  }

  private static void request(Actor actor, StepUpVerifier stepUp) {
    ChangeRequestService service =
        new ChangeRequestService(
            Clock.systemUTC(),
            new ChangeRequestRepository(jdbc),
            new SettingsRepository(jdbc),
            new SettingWriter(
                new SettingsRepository(jdbc),
                new SettingHistoryRepository(jdbc),
                writer,
                mock(ConfigEpoch.class)),
            new SettingRegistry(new MockEnvironment()),
            writer,
            stepUp,
            mock(IntegrationSecrets.class),
            mock(com.kovil.rbac.RolePermissionService.class));
    JsonNode value = json("9");
    tx.executeWithoutResult(s -> service.request(actor, CRITICAL_KEY, value, null, "tok"));
  }

  private static JsonNode json(String text) {
    return MAPPER.readTree(text);
  }

  private static long changeRequestCount() {
    return jdbc.sql("SELECT count(*) FROM change_request").query(Long.class).single();
  }
}
