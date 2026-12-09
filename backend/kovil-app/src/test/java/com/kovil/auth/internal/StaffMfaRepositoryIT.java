package com.kovil.auth.internal;

import static org.assertj.core.api.Assertions.assertThat;

import com.kovil.testing.PostgresIntegrationTest;
import java.util.List;
import javax.sql.DataSource;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.jdbc.datasource.DriverManagerDataSource;

/** Real SQL for staff TOTP activation and single-use recovery codes. Needs Docker. */
class StaffMfaRepositoryIT extends PostgresIntegrationTest {

  private static IdentityRepository identities;
  private static JdbcClient jdbc;
  private static long userId;

  @BeforeAll
  static void migrateAndSeed() {
    Flyway.configure()
        .dataSource(POSTGRES.getJdbcUrl(), POSTGRES.getUsername(), POSTGRES.getPassword())
        .locations("classpath:db/migration")
        .load()
        .migrate();
    DataSource ds =
        new DriverManagerDataSource(
            POSTGRES.getJdbcUrl(), POSTGRES.getUsername(), POSTGRES.getPassword());
    jdbc = JdbcClient.create(ds);
    identities = new IdentityRepository(jdbc);
    userId =
        jdbc.sql("INSERT INTO users (public_id) VALUES (gen_random_uuid()) RETURNING id")
            .query(Long.class)
            .single();
  }

  @Test
  void pendingSecretIsNotAFactorUntilActivated() {
    identities.upsertPendingTotp(userId, new byte[] {1, 2, 3});
    identities.upsertPendingTotp(userId, new byte[] {4, 5, 6});

    assertThat(identities.findPendingTotp(userId).orElseThrow()).containsExactly(4, 5, 6);
    assertThat(identities.hasTotp(userId)).isFalse();

    identities.insertTotp(userId, new byte[] {4, 5, 6}, 42L);

    assertThat(identities.hasTotp(userId)).isTrue();
    assertThat(identities.findPendingTotp(userId)).isEmpty();
    assertThat(identities.findTotp(userId)).isPresent();
  }

  @Test
  void recoveryCodeRedeemsOnlyOnce() {
    String hash = StaffRecoveryCodes.hash("ABCDE-FGHJK");
    identities.replaceRecoveryCodes(userId, List.of(hash));

    assertThat(identities.consumeRecoveryCode(userId, hash)).isTrue();
    assertThat(identities.consumeRecoveryCode(userId, hash)).isFalse();
  }
}
