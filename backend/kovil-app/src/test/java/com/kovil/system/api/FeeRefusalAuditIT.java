package com.kovil.system.api;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;

import com.kovil.audit.AuditRepository;
import com.kovil.audit.AuditWriter;
import com.kovil.shared.error.ProblemException;
import com.kovil.system.FeeRefusalAudit;
import com.kovil.system.SettingScheduleService;
import com.kovil.system.SettingsService;
import com.kovil.system.api.AdminSystemDtos.SettingUpdate;
import com.kovil.system.registry.SettingJson;
import com.kovil.testing.PostgresIntegrationTest;
import java.time.Clock;
import java.util.List;
import javax.sql.DataSource;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.jdbc.datasource.DataSourceTransactionManager;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * Needs Docker (CI). A generic write refused for a setting:write-only caller leaves its audit row.
 */
class FeeRefusalAuditIT extends PostgresIntegrationTest {

  private static final String KEY = "fees.pg.tossContractRateBp";
  private static final long ACTOR_ID = 1L;

  private static JdbcClient jdbc;
  private static SettingsController controller;
  private static DataSourceTransactionManager txManager;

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
    FeeRefusalAudit refusals =
        new FeeRefusalAudit(
            new AuditWriter(new AuditRepository(jdbc), Clock.systemUTC()), txManager);
    controller =
        new SettingsController(
            mock(SettingsService.class), mock(SettingScheduleService.class), refusals);
  }

  @Test
  void settingWriteOnlyRefusalCommitsItsAuditRow() {
    long before = auditCount();
    Authentication caller =
        new UsernamePasswordAuthenticationToken(
            ACTOR_ID + "", null, List.of(new SimpleGrantedAuthority("setting:write")));

    // The outer transaction rolls back, so the refusal row must have committed on its own.
    new TransactionTemplate(txManager)
        .executeWithoutResult(
            status -> {
              assertThatThrownBy(
                      () ->
                          controller.update(
                              caller, KEY, null, new SettingUpdate(SettingJson.of("30"))))
                  .isInstanceOf(ProblemException.class);
              status.setRollbackOnly();
            });
    assertThat(auditCount()).isEqualTo(before + 1);
    assertThat(latestRefusal().actorId()).isEqualTo(ACTOR_ID);
    assertThat(latestRefusal().target()).isEqualTo(KEY);
    assertThat(latestRefusal().action()).isEqualTo(FeeRefusalAudit.ACTION);
  }

  private record RefusalRow(long actorId, String target, String action) {}

  private static RefusalRow latestRefusal() {
    return jdbc.sql(
            "SELECT actor_id, target_id AS target, action FROM audit_log WHERE action = :a AND target_id = :t"
                + " ORDER BY id DESC LIMIT 1")
        .param("a", FeeRefusalAudit.ACTION)
        .param("t", KEY)
        .query(
            (rs, n) ->
                new RefusalRow(
                    rs.getLong("actor_id"), rs.getString("target"), rs.getString("action")))
        .single();
  }

  private static long auditCount() {
    return jdbc.sql("SELECT COUNT(*) FROM audit_log WHERE action = :a AND target_id = :t")
        .param("a", FeeRefusalAudit.ACTION)
        .param("t", KEY)
        .query(Long.class)
        .single();
  }
}
