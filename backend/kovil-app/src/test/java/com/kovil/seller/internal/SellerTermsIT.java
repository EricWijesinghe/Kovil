package com.kovil.seller.internal;

import static org.assertj.core.api.Assertions.assertThat;

import com.kovil.seller.api.SellerTermsDtos.TermsConsentDraft;
import com.kovil.testing.PostgresIntegrationTest;
import java.util.UUID;
import javax.sql.DataSource;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.jdbc.datasource.DriverManagerDataSource;

/** Needs Docker (CI). Real SQL for consent read, write and the idempotent repeat POST. */
class SellerTermsIT extends PostgresIntegrationTest {

  private static JdbcClient jdbc;
  private static SellerTermsService service;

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
    jdbc = JdbcClient.create(ds);
    service = new SellerTermsService(new SellerTermsRepository(jdbc));
  }

  @Test
  void consentIsStoredOnceAndRepeatPostIsNoOp() {
    long user = seedUser();
    TermsConsentDraft draft = new TermsConsentDraft(SellerTermsService.CURRENT_VERSION, true, true);
    assertThat(service.get(user).accepted()).isFalse();

    service.accept(user, draft);
    service.accept(user, draft);

    assertThat(service.get(user).accepted()).isTrue();
    long rows =
        jdbc.sql("SELECT count(*) FROM seller_terms_consent WHERE user_id = :u")
            .param("u", user)
            .query(Long.class)
            .single();
    assertThat(rows).isEqualTo(1L);
    boolean optIn =
        jdbc.sql("SELECT marketing_opt_in FROM seller_terms_consent WHERE user_id = :u")
            .param("u", user)
            .query(Boolean.class)
            .single();
    assertThat(optIn).isTrue();
  }

  private static long seedUser() {
    return jdbc.sql("INSERT INTO users (phone) VALUES (:p) RETURNING id")
        .param("p", "+82" + UUID.randomUUID().toString().replace("-", "").substring(0, 9))
        .query(Long.class)
        .single();
  }
}
