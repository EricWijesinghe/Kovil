package com.kovil.system;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.kovil.audit.AuditRepository;
import com.kovil.audit.AuditWriter;
import com.kovil.rbac.RolePermissionService;
import com.kovil.shared.security.Role;
import com.kovil.system.live.ConfigEpoch;
import com.kovil.system.registry.SettingCatalog;
import com.kovil.system.registry.SettingJson;
import com.kovil.system.registry.SettingRegistry;
import com.kovil.testing.PostgresIntegrationTest;
import com.kovil.user.api.UserAccount;
import com.kovil.user.api.UserAccounts;
import com.kovil.user.api.UserStatus;
import java.time.Clock;
import java.time.Instant;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import javax.sql.DataSource;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.jdbc.datasource.DataSourceTransactionManager;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.springframework.mock.env.MockEnvironment;

/**
 * Needs Docker (CI). A scheduled fee change whose creator lost the fee authority is refused,
 * audited.
 */
class FeeScheduledRefusalIT extends PostgresIntegrationTest {

  private static final String KEY = "fees.pg.tossContractRateBp";

  private static JdbcClient jdbc;
  private static DataSourceTransactionManager txManager;
  private static SettingScheduleService service;
  private static SettingScheduleRepository schedules;
  private static SettingsRepository settings;
  private static UserAccounts users;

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
    txManager = new DataSourceTransactionManager(ds);
    AuditWriter audit = new AuditWriter(new AuditRepository(jdbc), Clock.systemUTC());
    settings = new SettingsRepository(jdbc);
    schedules = new SettingScheduleRepository(jdbc);
    SettingRegistry registry = new SettingRegistry(SettingCatalog.ALL, new MockEnvironment());
    SettingChangePlanner planner = new SettingChangePlanner(registry);
    SettingWriter writer =
        new SettingWriter(
            settings, new SettingHistoryRepository(jdbc), audit, mock(ConfigEpoch.class));
    users = mock(UserAccounts.class);
    RolePermissionService rolePermissions = mock(RolePermissionService.class);
    when(rolePermissions.permissionsFor(any(), anyLong())).thenReturn(Set.of());
    service =
        new SettingScheduleService(
            Clock.systemUTC(),
            schedules,
            settings,
            registry,
            planner,
            new SettingRules(registry, planner),
            writer,
            mock(ChangeRequestService.class),
            audit,
            rolePermissions,
            users,
            txManager);
    jdbc.sql(
            "INSERT INTO system_settings (key, value, critical) VALUES (:k, '\"\"'::jsonb, false) ON CONFLICT DO NOTHING")
        .param("k", KEY)
        .update();
  }

  @Test
  void creatorWithoutFeeAuthorityIsRefusedAndAuditedNoWrite() {
    long creator = seedUser();
    when(users.findById(creator))
        .thenReturn(
            Optional.of(
                new UserAccount(
                    creator, UUID.randomUUID(), "n", "ko", UserStatus.ACTIVE, Set.of(Role.ADMIN))));
    UUID id = UUID.randomUUID();
    Instant now = Instant.now();
    schedules.insert(id, KEY, SettingJson.of("30").toString(), now.minusSeconds(60), creator, now);
    long before = refusalCount();

    service.applyDue(now);

    assertThat(schedules.find(id).orElseThrow().status()).isEqualTo("FAILED");
    assertThat(refusalCount()).isEqualTo(before + 1);
    assertThat(settings.find(KEY).orElseThrow().value().asString()).isEmpty();
  }

  private static long seedUser() {
    return jdbc.sql("INSERT INTO users (phone, public_id) VALUES (:phone, :pid) RETURNING id")
        .param("phone", "+8210" + String.format("%08d", System.nanoTime() % 100_000_000L))
        .param("pid", UUID.randomUUID())
        .query(Long.class)
        .single();
  }

  private static long refusalCount() {
    return jdbc.sql("SELECT COUNT(*) FROM audit_log WHERE action = :a AND target_id = :t")
        .param("a", "settings.schedule.refused")
        .param("t", KEY)
        .query(Long.class)
        .single();
  }
}
