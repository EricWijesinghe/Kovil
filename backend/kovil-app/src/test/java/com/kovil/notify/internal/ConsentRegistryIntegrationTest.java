package com.kovil.notify.internal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.kovil.testing.PostgresIntegrationTest;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.jdbc.datasource.DriverManagerDataSource;

/** Needs Docker (CI). Marketing consent: one active row, withdrawal always leaves evidence. */
class ConsentRegistryIntegrationTest extends PostgresIntegrationTest {

  private static JdbcClient jdbc;
  private static ConsentRegistry consents;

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
    consents = new ConsentRegistry(jdbc);
  }

  private long newUser() {
    return jdbc.sql(
            "INSERT INTO users (phone, public_id) VALUES (:phone, gen_random_uuid()) RETURNING id")
        .param("phone", "+8210" + System.nanoTime() % 100_000_000L)
        .query(Long.class)
        .single();
  }

  @Test
  void grantThenWithdrawFlipsStateAndKeepsHistory() {
    long user = newUser();

    consents.setMarketing(user, true, "2026-12", "WEB");
    assertThat(consents.marketingGranted(user)).isTrue();

    consents.setMarketing(user, false, "2026-12", "WEB");
    assertThat(consents.marketingGranted(user)).isFalse();
    assertThat(consents.history(user))
        .singleElement()
        .satisfies(
            row -> {
              assertThat(row.kind()).isEqualTo("MARKETING");
              assertThat(row.withdrawnAt()).isNotNull();
            });
  }

  @Test
  void regrantKeepsOneActiveRow() {
    long user = newUser();

    consents.setMarketing(user, true, "2026-12", "APP");
    consents.setMarketing(user, true, "2027-01", "APP");

    assertThat(consents.history(user)).hasSize(2);
    assertThat(consents.history(user).stream().filter(r -> r.withdrawnAt() == null)).hasSize(1);
  }

  @Test
  void withdrawalWithoutActiveConsentStillRecordsRefusal() {
    long user = newUser();

    consents.setMarketing(user, false, "2026-12", "WEB");

    assertThat(consents.history(user)).singleElement();
    assertThat(consents.marketingGranted(user)).isFalse();
  }

  @Test
  void partialUniqueIndexRejectsSecondActiveRow() {
    long user = newUser();

    assertThatThrownBy(
            () ->
                jdbc.sql(
                        """
                        INSERT INTO consent (user_id, kind, version) VALUES
                          (:u, 'MARKETING', 'a'), (:u, 'MARKETING', 'b')
                        """)
                    .param("u", user)
                    .update())
        .isInstanceOf(RuntimeException.class);
  }
}
