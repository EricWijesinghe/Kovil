package com.kovil.notice.internal;

import static org.assertj.core.api.Assertions.assertThat;

import com.kovil.testing.PostgresIntegrationTest;
import java.util.List;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.jdbc.datasource.DriverManagerDataSource;

/** Needs Docker (CI). Notice rows, audience filter and fan-out recipient queries. */
class NoticeRepositoryIntegrationTest extends PostgresIntegrationTest {

  private static JdbcClient jdbc;
  private static NoticeRepository repo;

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
    repo = new NoticeRepository(jdbc);
  }

  private long newUser(String status) {
    return jdbc.sql(
            "INSERT INTO users (phone, public_id, status) VALUES (:phone, gen_random_uuid(), :status) RETURNING id")
        .param("phone", "+8210" + System.nanoTime() % 100_000_000L)
        .param("status", status)
        .query(Long.class)
        .single();
  }

  @Test
  void publishedNoticesFilterByAudienceNewestFirst() {
    long admin = newUser("ACTIVE");
    repo.insert(admin, "CONSUMER", "Hours", "Closed Monday", false);
    repo.insert(admin, "SELLER", "Fee change", "New fee", true);

    assertThat(repo.list("SELLER", 50)).extracting(n -> n.title()).containsExactly("Fee change");
    assertThat(repo.list(null, 50)).hasSizeGreaterThanOrEqualTo(2);
  }

  @Test
  void sellerRecipientsAreActiveSellersOnly() {
    long seller = newUser("ACTIVE");
    long suspended = newUser("SUSPENDED");
    long customer = newUser("ACTIVE");
    jdbc.sql("INSERT INTO user_role (user_id, role) VALUES (:id, 'SELLER')")
        .param("id", seller)
        .update();
    jdbc.sql("INSERT INTO user_role (user_id, role) VALUES (:id, 'SELLER')")
        .param("id", suspended)
        .update();

    List<Long> sellers = repo.sellerRecipients();

    assertThat(sellers).contains(seller).doesNotContain(suspended, customer);
  }
}
