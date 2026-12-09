package com.kovil.system;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.kovil.testing.PostgresIntegrationTest;
import java.util.List;
import java.util.UUID;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.jdbc.datasource.DriverManagerDataSource;

/** V44 schema: seeds, array round-trip, upsert, and CHECK constraints. */
class FeatureFlagRepositoryTest extends PostgresIntegrationTest {

  private static JdbcClient jdbc;
  private static FeatureFlagRepository repository;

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
    repository = new FeatureFlagRepository(jdbc);
  }

  @Test
  void killSwitchSeedsExist() {
    assertThat(repository.find("kill.payments")).isPresent();
    assertThat(repository.find("ai.claude.enabled").orElseThrow().enabled()).isFalse();
  }

  @Test
  void upsertRoundTripsTargetArraysAndEditor() {
    long editor = newUser();
    String key = "promo.test_" + System.nanoTime() % 1_000_000;
    FeatureFlag flag =
        new FeatureFlag(
            key, true, 25, List.of("ADMIN", "SELLER"), List.of("ko-KR"), false, null, null);

    repository.upsert(flag, editor);
    FeatureFlag stored = repository.find(key).orElseThrow();

    assertThat(stored.rolloutPct()).isEqualTo(25);
    assertThat(stored.targetRoles()).containsExactly("ADMIN", "SELLER");
    assertThat(stored.targetLocales()).containsExactly("ko-KR");
    assertThat(stored.updatedBy()).isNotNull();
  }

  @Test
  void upsertReplacesExistingRowAndEmptyTargetsMeanEveryone() {
    long editor = newUser();
    String key = "promo.reset_" + System.nanoTime() % 1_000_000;
    repository.upsert(
        new FeatureFlag(key, true, 10, List.of("ADMIN"), List.of(), false, null, null), editor);

    repository.upsert(
        new FeatureFlag(key, false, 100, List.of(), List.of(), true, null, null), editor);
    FeatureFlag stored = repository.find(key).orElseThrow();

    assertThat(stored.enabled()).isFalse();
    assertThat(stored.killSwitch()).isTrue();
    assertThat(stored.targetRoles()).isEmpty();
  }

  @Test
  void rolloutOutsideZeroToHundredIsRejectedByDatabase() {
    long editor = newUser();
    String key = "promo.bad_" + System.nanoTime() % 1_000_000;

    assertThatThrownBy(
            () ->
                repository.upsert(
                    new FeatureFlag(key, true, 101, List.of(), List.of(), false, null, null),
                    editor))
        .isInstanceOf(DataIntegrityViolationException.class);
  }

  private static long newUser() {
    return jdbc.sql("INSERT INTO users (phone, public_id) VALUES (:phone, :pid) RETURNING id")
        .param("phone", "+8210" + (System.nanoTime() % 100_000_000L))
        .param("pid", UUID.randomUUID())
        .query(Long.class)
        .single();
  }
}
