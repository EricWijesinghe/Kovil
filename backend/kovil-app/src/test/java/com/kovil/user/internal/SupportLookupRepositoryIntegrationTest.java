package com.kovil.user.internal;

import static org.assertj.core.api.Assertions.assertThat;

import com.kovil.testing.PostgresIntegrationTest;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.jdbc.datasource.DriverManagerDataSource;

/**
 * Needs Docker (CI). Support search matches names and exact blind indexes; consents keep the latest
 * kind.
 */
class SupportLookupRepositoryIntegrationTest extends PostgresIntegrationTest {

  private static JdbcClient jdbc;
  private static SupportLookupRepository repo;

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
    repo = new SupportLookupRepository(jdbc);
  }

  private long newUser(String name, String emailBidx) {
    return jdbc.sql(
            """
            INSERT INTO users (phone, public_id, display_name, email_bidx)
            VALUES (:phone, gen_random_uuid(), :name, :bidx) RETURNING id
            """)
        .param("phone", "+8211" + System.nanoTime() % 100_000_000L)
        .param("name", name)
        .param("bidx", emailBidx)
        .query(Long.class)
        .single();
  }

  @Test
  void nameSearchIsCaseInsensitiveAndEscapesWildcards() {
    newUser("Zed Quartz", null);
    newUser("Plain Name", null);

    assertThat(repo.search("%quartz%", "", "", 20)).hasSize(1);
    assertThat(repo.search("%50\\%%", "", "", 20)).isEmpty();
  }

  @Test
  void exactEmailBlindIndexFindsTheMember() {
    newUser("Ada Lovelace", "bidx-ada-1");

    assertThat(repo.search("%nomatch%", "bidx-ada-1", "", 20)).hasSize(1);
    assertThat(repo.search("%nomatch%", "", "", 20)).isEmpty();
  }

  @Test
  void consentsReportTheLatestRecordPerKind() {
    long user = newUser("Consent Case", null);
    jdbc.sql(
            """
            INSERT INTO consent (user_id, kind, version, granted_at, withdrawn_at)
            VALUES (:u, 'MARKETING', 'v1', now() - interval '2 days', now() - interval '1 day')
            """)
        .param("u", user)
        .update();
    jdbc.sql("INSERT INTO consent (user_id, kind, version) VALUES (:u, 'MARKETING', 'v2')")
        .param("u", user)
        .update();

    assertThat(repo.consents(user))
        .singleElement()
        .satisfies(
            c -> {
              assertThat(c.purpose()).isEqualTo("MARKETING");
              assertThat(c.granted()).isTrue();
            });
  }
}
