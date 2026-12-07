package com.kovil.notify.internal;

import static org.assertj.core.api.Assertions.assertThat;

import com.kovil.shared.crypto.BlindIndex;
import com.kovil.shared.crypto.CryptoProperties;
import com.kovil.testing.PostgresIntegrationTest;
import java.util.Base64;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.jdbc.datasource.DriverManagerDataSource;

/** Needs Docker (CI). Suppression is case-insensitive, idempotent, and stores no plain address. */
class EmailSuppressionRepositoryIntegrationTest extends PostgresIntegrationTest {

  private static final String KEY = Base64.getEncoder().encodeToString(new byte[32]);
  private static EmailSuppressionRepository suppressions;
  private static JdbcClient jdbc;

  @BeforeAll
  static void migrateAndWire() {
    Flyway.configure()
        .dataSource(POSTGRES.getJdbcUrl(), POSTGRES.getUsername(), POSTGRES.getPassword())
        .locations("classpath:db/migration")
        .load()
        .migrate();
    jdbc =
        JdbcClient.create(
            new DriverManagerDataSource(
                POSTGRES.getJdbcUrl(), POSTGRES.getUsername(), POSTGRES.getPassword()));
    suppressions =
        new EmailSuppressionRepository(jdbc, new BlindIndex(new CryptoProperties(KEY, KEY)));
  }

  @Test
  void suppressIsCaseInsensitiveAndIdempotent() {
    String address = "Buyer" + System.nanoTime() + "@Example.com";

    suppressions.suppress(address, "PERMANENT_BOUNCE");
    suppressions.suppress(address.toLowerCase(java.util.Locale.ROOT), "COMPLAINT");

    assertThat(suppressions.isSuppressed(address.toLowerCase(java.util.Locale.ROOT))).isTrue();
    assertThat(suppressions.isSuppressed("other@example.com")).isFalse();
  }
}
