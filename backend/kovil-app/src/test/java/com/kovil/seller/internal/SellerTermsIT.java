package com.kovil.seller.internal;

import static org.assertj.core.api.Assertions.assertThat;

import com.kovil.seller.api.SellerTermsDtos.TermsConsentDraft;
import com.kovil.testing.PostgresIntegrationTest;
import java.time.Instant;
import java.util.UUID;
import javax.sql.DataSource;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.jdbc.datasource.DriverManagerDataSource;

/**
 * Needs Docker (CI). Real SQL for consent read, write, the idempotent repeat POST and later
 * marketing opt-in/out changes with their timestamp.
 */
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

  @Test
  void omittedMarketingItemIsStoredAsNotAgreedWithATimestamp() {
    long user = seedUser();

    service.accept(user, draft(null));

    var view = service.get(user);
    assertThat(view.accepted()).isTrue();
    assertThat(view.marketingOptIn()).isFalse();
    assertThat(view.marketingChangedAt()).isNotNull();
  }

  @Test
  void laterPostChangesMarketingAndStampsTheChange() {
    long user = seedUser();
    service.accept(user, draft(true));
    Instant past = backdateMarketingChange(user);

    service.accept(user, draft(false));

    var view = service.get(user);
    assertThat(view.marketingOptIn()).isFalse();
    assertThat(view.marketingChangedAt()).isAfter(past);
    assertThat(rowCount(user)).isEqualTo(1L);
  }

  @Test
  void repostWithoutMarketingOrWithSameValueKeepsChoiceAndTimestamp() {
    long user = seedUser();
    service.accept(user, draft(true));
    Instant past = backdateMarketingChange(user);

    service.accept(user, draft(null));
    service.accept(user, draft(true));

    var view = service.get(user);
    assertThat(view.marketingOptIn()).isTrue();
    assertThat(view.marketingChangedAt()).isEqualTo(past);
  }

  private static TermsConsentDraft draft(Boolean marketing) {
    return new TermsConsentDraft(SellerTermsService.CURRENT_VERSION, true, marketing);
  }

  private static Instant backdateMarketingChange(long user) {
    Instant past = Instant.parse("2026-01-01T00:00:00Z");
    jdbc.sql("UPDATE seller_terms_consent SET marketing_changed_at = :t WHERE user_id = :u")
        .param("t", java.sql.Timestamp.from(past))
        .param("u", user)
        .update();
    return past;
  }

  private static long rowCount(long user) {
    return jdbc.sql("SELECT count(*) FROM seller_terms_consent WHERE user_id = :u")
        .param("u", user)
        .query(Long.class)
        .single();
  }

  private static long seedUser() {
    return jdbc.sql("INSERT INTO users (phone) VALUES (:p) RETURNING id")
        .param("p", "+82" + UUID.randomUUID().toString().replace("-", "").substring(0, 9))
        .query(Long.class)
        .single();
  }
}
