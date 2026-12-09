package com.kovil.notify.internal;

import static org.assertj.core.api.Assertions.assertThat;

import com.kovil.testing.PostgresIntegrationTest;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.jdbc.datasource.DriverManagerDataSource;

/**
 * Needs Docker (CI). Chat and Community switches default on and round-trip through
 * notification_preference.
 */
class PreferenceRepositoryIntegrationTest extends PostgresIntegrationTest {

  private static JdbcClient jdbc;
  private static PreferenceRepository preferences;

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
    preferences = new PreferenceRepository(jdbc);
  }

  private long newUser() {
    return jdbc.sql(
            "INSERT INTO users (phone, public_id) VALUES (:phone, gen_random_uuid()) RETURNING id")
        .param("phone", "+8210" + System.nanoTime() % 100_000_000L)
        .query(Long.class)
        .single();
  }

  @Test
  void topicSwitchesDefaultOnAndRoundTrip() {
    long user = newUser();

    Preferences defaults = preferences.get(user);
    assertThat(defaults.topics()).isEqualTo(new Preferences.Topics(true, true));

    Preferences.Toggles on = new Preferences.Toggles(true, false, true);
    preferences.save(
        user, new Preferences(on, defaults.marketing(), new Preferences.Topics(false, true)));

    Preferences saved = preferences.get(user);
    assertThat(saved.topics()).isEqualTo(new Preferences.Topics(false, true));
    assertThat(saved.service()).isEqualTo(on);
  }
}
