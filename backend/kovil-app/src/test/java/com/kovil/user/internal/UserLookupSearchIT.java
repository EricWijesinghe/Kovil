package com.kovil.user.internal;

import static org.assertj.core.api.Assertions.assertThat;

import com.kovil.testing.PostgresIntegrationTest;
import com.kovil.user.api.UserLookupService;
import java.util.UUID;
import javax.sql.DataSource;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.jdbc.datasource.DriverManagerDataSource;

/** Name search matches LIKE wildcards literally, against real Postgres. Needs Docker. */
class UserLookupSearchIT extends PostgresIntegrationTest {

  private static UserLookupRepository lookup;

  @BeforeAll
  static void migrate() {
    Flyway.configure()
        .dataSource(POSTGRES.getJdbcUrl(), POSTGRES.getUsername(), POSTGRES.getPassword())
        .locations("classpath:db/migration")
        .load()
        .migrate();
    DataSource ds =
        new DriverManagerDataSource(
            POSTGRES.getJdbcUrl(), POSTGRES.getUsername(), POSTGRES.getPassword());
    JdbcClient jdbc = JdbcClient.create(ds);
    lookup = new UserLookupRepository(jdbc);
    jdbc.sql("INSERT INTO users (public_id, display_name) VALUES (:p, :n)")
        .param("p", UUID.randomUUID())
        .param("n", "Discount 100% off")
        .update();
    jdbc.sql("INSERT INTO users (public_id, display_name) VALUES (:p, :n)")
        .param("p", UUID.randomUUID())
        .param("n", "Mia Tran")
        .update();
  }

  @Test
  void percentWildcardDoesNotMatchEveryName() {
    assertThat(lookup.searchNames(UserLookupService.likePattern("%%"), 0, 100)).isEmpty();
  }

  @Test
  void underscoreIsLiteral() {
    assertThat(lookup.searchNames(UserLookupService.likePattern("a_"), 0, 100)).isEmpty();
  }

  @Test
  void literalPercentStillMatches() {
    assertThat(lookup.searchNames(UserLookupService.likePattern("100%"), 0, 100)).hasSize(1);
  }
}
