package com.kovil.fit.internal;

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

/** Schema rules from V49 (metrics only with opt-in) and profile/usual-size round trips. */
class FitRepositoryTest extends PostgresIntegrationTest {

  private static JdbcClient jdbc;
  private static FitRepository repository;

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
    repository = new FitRepository(jdbc);
  }

  @Test
  void upsertReplacesProfileForSameUser() {
    long user = newUser();
    repository.upsertProfile(user, true, new byte[] {1}, new byte[] {2}, "CURVY");
    repository.upsertProfile(user, false, null, null, "SLIM");

    FitProfileRow row = repository.findProfile(user).orElseThrow();
    assertThat(row.bodyOptIn()).isFalse();
    assertThat(row.heightEnc()).isNull();
    assertThat(row.bodyShape()).isEqualTo("SLIM");
  }

  @Test
  void metricsWithoutOptInAreRejected() {
    long user = newUser();

    assertThatThrownBy(() -> repository.upsertProfile(user, false, new byte[] {1}, null, null))
        .isInstanceOf(DataIntegrityViolationException.class);
  }

  @Test
  void usualSizesResolveSlugAndRejectUnknownCategory() {
    long user = newUser();
    String slug =
        jdbc.sql("SELECT slug FROM categories ORDER BY id LIMIT 1").query(String.class).single();

    assertThat(repository.insertUsualSize(user, slug, "M")).isEqualTo(1);
    assertThat(repository.insertUsualSize(user, "no-such-category", "M")).isZero();
    assertThat(repository.findUsualSizes(user)).containsExactly(new UsualSizeRow(slug, "M"));

    repository.deleteUsualSizes(user);
    assertThat(repository.findUsualSizes(user)).isEmpty();
  }

  @Test
  void chartSizesOfUnknownProductAreEmpty() {
    assertThat(repository.chartSizes(Long.MAX_VALUE)).isEqualTo(List.of());
    assertThat(repository.findLiveProduct(UUID.randomUUID())).isEmpty();
  }

  private static long newUser() {
    return jdbc.sql("INSERT INTO users (phone, public_id) VALUES (:phone, :pid) RETURNING id")
        .param("phone", "+8210" + (System.nanoTime() % 100_000_000L))
        .param("pid", UUID.randomUUID())
        .query(Long.class)
        .single();
  }
}
