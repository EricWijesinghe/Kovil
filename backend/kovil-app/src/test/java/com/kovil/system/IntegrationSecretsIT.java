package com.kovil.system;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;

import com.kovil.audit.AuditRepository;
import com.kovil.audit.AuditWriter;
import com.kovil.shared.crypto.FieldCipher;
import com.kovil.shared.security.Actor;
import com.kovil.shared.security.Role;
import com.kovil.shared.security.StepUpVerifier;
import com.kovil.system.live.ConfigEpoch;
import com.kovil.system.live.ConfigStreamHub;
import com.kovil.system.registry.SettingJson;
import com.kovil.system.registry.SettingRegistry;
import com.kovil.testing.PostgresIntegrationTest;
import java.time.Clock;
import java.util.Set;
import java.util.UUID;
import javax.crypto.spec.SecretKeySpec;
import javax.sql.DataSource;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.jdbc.datasource.DataSourceTransactionManager;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.springframework.mock.env.MockEnvironment;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * Needs Docker (CI). A juso confirm key goes through change_request: no plaintext in the request
 * row, the audit trail, or the secret table; apply stores an envelope; clear removes it.
 */
class IntegrationSecretsIT extends PostgresIntegrationTest {

  private static final String JUSO = "integrations.juso.confm_key";
  private static final String MAPS = "integrations.maps.kakao_api_key";
  private static final String PLAIN = "plain-key-ABCD1234";
  private static final StepUpVerifier FRESH = (actor, token) -> true;
  private static final Actor DEVELOPER = new Actor(1L, Set.of(Role.DEVELOPER));

  private static JdbcClient jdbc;
  private static TransactionTemplate tx;
  private static ChangeRequestService changes;
  private static IntegrationSecrets secrets;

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
    AuditWriter writer = new AuditWriter(new AuditRepository(jdbc), Clock.systemUTC());
    SettingRegistry registry = new SettingRegistry(new MockEnvironment());
    FieldCipher cipher = new FieldCipher(() -> new SecretKeySpec(new byte[32], "AES"));
    secrets =
        new IntegrationSecrets(
            new com.kovil.shared.crypto.SecretSealer(
                new com.kovil.shared.crypto.LocalKeyEncryptionKeyProvider(
                    java.util.Base64.getEncoder().encodeToString(new byte[32]), "", null),
                cipher),
            new IntegrationSecretRepository(jdbc),
            mock(ConfigEpoch.class),
            registry,
            new SettingsRepository(jdbc),
            Clock.systemUTC(),
            new ConfigStreamHub());
    changes =
        new ChangeRequestService(
            Clock.systemUTC(),
            new ChangeRequestRepository(jdbc),
            new SettingsRepository(jdbc),
            new SettingWriter(
                new SettingsRepository(jdbc),
                new SettingHistoryRepository(jdbc),
                writer,
                mock(ConfigEpoch.class)),
            registry,
            writer,
            FRESH,
            secrets,
            mock(com.kovil.rbac.RolePermissionService.class));
  }

  @Test
  void secretWriteGoesThroughChangeRequestAndNeverStoresPlaintext() {
    UUID id = requestId(JUSO, PLAIN);

    assertThat(column("proposed_value", id)).doesNotContain(PLAIN).contains("last4");
    assertThat(count("audit_log", "after_state", PLAIN)).isZero();
    assertThatThrownBy(() -> tx.executeWithoutResult(s -> changes.apply(DEVELOPER, id, "tok")))
        .hasMessageContaining("cooldown");

    passCooldown(id);
    tx.executeWithoutResult(s -> changes.apply(DEVELOPER, id, "tok"));

    IntegrationSecretRepository.Row row = secrets.row(JUSO).orElseThrow();
    assertThat(row.set()).isTrue();
    assertThat(row.last4()).isEqualTo("1234");
    assertThat(secrets.secret(JUSO)).contains(PLAIN);
    assertThat(count("audit_log", "after_state", PLAIN)).isZero();
    assertThat(count("audit_log", "before_state", PLAIN)).isZero();
  }

  @Test
  void clearRemovesTheEnvelopeButKeepsTheAuditTrail() {
    UUID set = requestId(MAPS, "maps-key-WXYZ9876");
    passCooldown(set);
    tx.executeWithoutResult(s -> changes.apply(DEVELOPER, set, "tok"));
    assertThat(secrets.secret(MAPS)).contains("maps-key-WXYZ9876");

    UUID clear = requestId(MAPS, "");
    passCooldown(clear);
    tx.executeWithoutResult(s -> changes.apply(DEVELOPER, clear, "tok"));

    assertThat(secrets.row(MAPS).orElseThrow().set()).isFalse();
    assertThat(secrets.secret(MAPS)).isEmpty();
  }

  private static UUID requestId(String key, String value) {
    changes.request(DEVELOPER, key, SettingJson.of(value), null, "tok");
    return pendingId(key);
  }

  private static UUID pendingId(String key) {
    return jdbc.sql("SELECT id FROM change_request WHERE setting_key = :key AND status = 'PENDING'")
        .param("key", key)
        .query(UUID.class)
        .single();
  }

  /** Moves the request back 25 h so the 24 h cooldown has elapsed; keeps the table's CHECK true. */
  private static void passCooldown(UUID id) {
    jdbc.sql(
            "UPDATE change_request SET requested_at = now() - interval '25 hours',"
                + " applicable_at = now() - interval '1 hour' WHERE id = :id")
        .param("id", id)
        .update();
  }

  private static String column(String name, UUID id) {
    return jdbc.sql("SELECT " + name + "::text FROM change_request WHERE id = :id")
        .param("id", id)
        .query(String.class)
        .single();
  }

  private static long count(String table, String column, String needle) {
    return jdbc.sql("SELECT count(*) FROM " + table + " WHERE " + column + "::text LIKE :needle")
        .param("needle", "%" + needle + "%")
        .query(Long.class)
        .single();
  }
}
