package com.kovil.rbac;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.kovil.audit.AuditRepository;
import com.kovil.audit.AuditWriter;
import com.kovil.shared.error.ProblemException;
import com.kovil.shared.security.Actor;
import com.kovil.shared.security.Role;
import com.kovil.testing.PostgresIntegrationTest;
import java.time.Clock;
import java.util.Set;
import java.util.UUID;
import javax.sql.DataSource;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.jdbc.datasource.DataSourceTransactionManager;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * Needs Docker (CI). Per-rule guard checks through the real service, repository and audit chain.
 */
class RoleGuardRulesIT extends PostgresIntegrationTest {

  private static JdbcClient jdbc;
  private static RoleService service;
  private static TransactionTemplate tx;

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
    RoleRepository roles = new RoleRepository(jdbc);
    service = new RoleService(roles, new AuditWriter(new AuditRepository(jdbc), Clock.systemUTC()));
  }

  @Test
  void nobodyEditsOwnRoles() {
    User developer = newUser();
    Actor self = new Actor(developer.id(), Set.of(Role.DEVELOPER));
    assertThatThrownBy(() -> grant(self, developer.publicId(), Role.STAFF))
        .isInstanceOf(ProblemException.class)
        .hasMessageContaining("own roles");
    assertThat(roleRows(developer.id())).isZero();
    assertThat(grantAudits(developer.publicId())).isZero();
  }

  @Test
  void adminCannotGrantAdminOrDeveloper() {
    Actor admin = new Actor(newUser().id(), Set.of(Role.ADMIN));
    for (Role forbidden : new Role[] {Role.ADMIN, Role.DEVELOPER}) {
      User target = newUser();
      assertThatThrownBy(() -> grant(admin, target.publicId(), forbidden))
          .isInstanceOf(ProblemException.class);
      assertThat(roleRows(target.id())).isZero();
      assertThat(grantAudits(target.publicId())).isZero();
    }
  }

  @Test
  void adminGrantOfStaffIsAppliedAndAudited() {
    Actor admin = new Actor(newUser().id(), Set.of(Role.ADMIN));
    User target = newUser();
    grant(admin, target.publicId(), Role.STAFF);
    assertThat(roleRows(target.id())).isOne();
    assertThat(grantAudits(target.publicId())).isOne();
  }

  @Test
  void auditReadIsSeededForAdminAndDeveloperOnly() {
    var holders =
        jdbc.sql("SELECT role FROM role_permission WHERE permission = 'audit:read' ORDER BY role")
            .query(String.class)
            .list();
    assertThat(holders).containsExactly("ADMIN", "DEVELOPER");
  }

  private void grant(Actor actor, UUID target, Role role) {
    tx.executeWithoutResult(s -> service.grant(actor, target, role));
  }

  private User newUser() {
    return jdbc.sql(
            "INSERT INTO users (phone) VALUES ('+8210' || lpad(floor(random() * 1e8)::text, 8,"
                + " '0')) RETURNING id, public_id")
        .query((rs, n) -> new User(rs.getLong("id"), rs.getObject("public_id", UUID.class)))
        .single();
  }

  private static long roleRows(long userId) {
    return jdbc.sql("SELECT count(*) FROM user_role WHERE user_id = :u")
        .param("u", userId)
        .query(Long.class)
        .single();
  }

  private static long grantAudits(UUID target) {
    return jdbc.sql(
            "SELECT count(*) FROM audit_log WHERE action = 'role.granted' AND target_id = :t")
        .param("t", target.toString())
        .query(Long.class)
        .single();
  }

  private record User(long id, UUID publicId) {}
}
