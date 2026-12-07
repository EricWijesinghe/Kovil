package com.kovil.address.internal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.kovil.testing.PostgresIntegrationTest;
import java.util.UUID;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.jdbc.datasource.DriverManagerDataSource;

/** Schema rules from V22 (default uniqueness, country-specific road columns, owner scoping). */
class AddressRepositoryTest extends PostgresIntegrationTest {

  private static JdbcClient jdbc;
  private static AddressRepository repository;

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
    repository = new AddressRepository(jdbc);
  }

  @Test
  void ownerScopingHidesOtherUsersRows() {
    long owner = newUser();
    long other = newUser();
    UUID id = UUID.randomUUID();
    repository.insert(owner, id, fields(false, "KR"));

    assertThat(repository.findOwned(id, owner)).isPresent();
    assertThat(repository.findOwned(id, other)).isEmpty();
    assertThat(repository.delete(id, other)).isZero();
  }

  @Test
  void atMostOneDefaultPerUser() {
    long user = newUser();
    repository.insert(user, UUID.randomUUID(), fields(true, "KR"));

    assertThatThrownBy(() -> repository.insert(user, UUID.randomUUID(), fields(true, "KR")))
        .isInstanceOf(DataIntegrityViolationException.class);
  }

  @Test
  void krRowNeedsKoreanRoadColumn() {
    long user = newUser();
    AddressFields noRoadKo =
        new AddressFields(
            "KR", new byte[] {1}, new byte[] {1}, null, null, new byte[] {1}, "06200", false);

    assertThatThrownBy(() -> repository.insert(user, UUID.randomUUID(), noRoadKo))
        .isInstanceOf(DataIntegrityViolationException.class);
  }

  private static long newUser() {
    return jdbc.sql("INSERT INTO users (phone, public_id) VALUES (:phone, :pid) RETURNING id")
        .param("phone", "+8210" + (System.nanoTime() % 100_000_000L))
        .param("pid", UUID.randomUUID())
        .query(Long.class)
        .single();
  }

  private static AddressFields fields(boolean isDefault, String country) {
    byte[] sealed = {1, 2, 3};
    return new AddressFields(country, sealed, sealed, sealed, null, sealed, "06200", isDefault);
  }
}
