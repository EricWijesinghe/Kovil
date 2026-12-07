package com.kovil.auth.internal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.kovil.testing.PostgresIntegrationTest;
import java.util.UUID;
import javax.sql.DataSource;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.jdbc.datasource.DriverManagerDataSource;

/** Real SQL for passkey storage and the signature-counter guard. Needs Docker. */
class PasskeyRepositoryIT extends PostgresIntegrationTest {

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
    userId =
        jdbc.sql("INSERT INTO users (public_id) VALUES (gen_random_uuid()) RETURNING id")
            .query(Long.class)
            .single();
  }

  @Test
  void insertThenFindByCredentialId() {
    PasskeyRepository repo = new PasskeyRepository(jdbc);
    byte[] credId = randomId();
    repo.insert(userId, credId, new byte[] {1, 2, 3}, 0L);

    PasskeyRepository.Stored stored = repo.findByCredentialId(credId).orElseThrow();
    assertThat(stored.userId()).isEqualTo(userId);
    assertThat(stored.attestedCredential()).containsExactly(1, 2, 3);
    assertThat(repo.findByCredentialId(randomId())).isEmpty();
  }

  @Test
  void duplicateCredentialIsRejected() {
    PasskeyRepository repo = new PasskeyRepository(jdbc);
    byte[] credId = randomId();
    repo.insert(userId, credId, new byte[] {9}, 0L);

    assertThatThrownBy(() -> repo.insert(userId, credId, new byte[] {9}, 0L))
        .isInstanceOf(DuplicateKeyException.class);
  }

  @Test
  void counterMustAdvanceSoClonesAreRefused() {
    PasskeyRepository repo = new PasskeyRepository(jdbc);
    byte[] credId = randomId();
    repo.insert(userId, credId, new byte[] {4}, 0L);
    long id = repo.findByCredentialId(credId).orElseThrow().id();

    assertThat(repo.advanceCounter(id, 5L)).isTrue();
    assertThat(repo.advanceCounter(id, 5L)).isFalse();
    assertThat(repo.advanceCounter(id, 4L)).isFalse();
    assertThat(repo.advanceCounter(id, 6L)).isTrue();
  }

  @Test
  void zeroCounterAuthenticatorsStillSignIn() {
    PasskeyRepository repo = new PasskeyRepository(jdbc);
    byte[] credId = randomId();
    repo.insert(userId, credId, new byte[] {5}, 0L);
    long id = repo.findByCredentialId(credId).orElseThrow().id();

    assertThat(repo.advanceCounter(id, 0L)).isTrue();
    assertThat(repo.advanceCounter(id, 0L)).isTrue();
  }

  private static byte[] randomId() {
    return UUID.randomUUID().toString().getBytes(java.nio.charset.StandardCharsets.UTF_8);
  }
}
