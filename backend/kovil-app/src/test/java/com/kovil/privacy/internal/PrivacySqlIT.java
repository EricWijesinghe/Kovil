package com.kovil.privacy.internal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.kovil.privacy.api.PrivacyDtos.DeletionView;
import com.kovil.privacy.api.PrivacyDtos.DocumentView;
import com.kovil.privacy.api.PrivacyDtos.PublishRequest;
import com.kovil.shared.web.ApiException;
import com.kovil.testing.PostgresIntegrationTest;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Set;
import java.util.UUID;
import javax.sql.DataSource;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.jdbc.datasource.DriverManagerDataSource;

/** Acceptance, deletion, purge and 국외이전 flag under real SQL. Needs Docker for Testcontainers. */
class PrivacySqlIT extends PostgresIntegrationTest {

  private static final Instant T0 = Instant.parse("2026-12-08T00:00:00Z");
  private static JdbcClient jdbc;
  private static PolicyService policies;
  private static AcceptanceService acceptances;
  private static DeletionService deletion;
  private static SubjectRepository subjects;
  private static TransferRegister transfers;

  @BeforeAll
  static void setUp() {
    Flyway.configure()
        .dataSource(POSTGRES.getJdbcUrl(), POSTGRES.getUsername(), POSTGRES.getPassword())
        .locations("classpath:db/migration")
        .load()
        .migrate();
    DataSource ds =
        new DriverManagerDataSource(
            POSTGRES.getJdbcUrl(), POSTGRES.getUsername(), POSTGRES.getPassword());
    jdbc = JdbcClient.create(ds);
    Clock clock = Clock.fixed(T0, ZoneOffset.UTC);
    LegalDocumentRepository docs = new LegalDocumentRepository(jdbc);
    AcceptanceRepository accs = new AcceptanceRepository(jdbc);
    policies = new PolicyService(docs, accs, clock, "https://runbook.example/breach");
    acceptances = new AcceptanceService(docs, accs, clock);
    subjects = new SubjectRepository(jdbc);
    deletion =
        new DeletionService(
            subjects,
            new RetentionRuleRepository(jdbc),
            new DeletionBlockerRepository(jdbc),
            clock);
    transfers = new TransferRegister(jdbc, clock);
  }

  @Test
  void newVersionOfRequiredDocumentForcesReconsent() {
    long user = user();
    DocumentView terms = publish("TERMS", "1.0.0");
    DocumentView privacy = publish("PRIVACY_POLICY", "1.0.0");
    acceptances.accept(user, Set.of(terms.id(), privacy.id()), AcceptanceService.SIGNUP);
    assertThat(policies.status(user).reconsentRequired()).isFalse();

    DocumentView privacy2 = publishAt("PRIVACY_POLICY", "1.1.0", true, T0.minusSeconds(30));

    assertThat(policies.status(user).reconsentRequired()).isTrue();
    acceptances.accept(user, Set.of(terms.id(), privacy2.id()), AcceptanceService.RECONSENT);
    assertThat(policies.status(user).reconsentRequired()).isFalse();
    assertThat(policies.status(user).breachRunbookUrl()).startsWith("https://");
  }

  @Test
  void sellerDocumentsStayOutOfTheCustomerSet() {
    publish("SELLER_TERMS", "seller-it-1", true);

    assertThat(policies.current(PolicyService.Audience.SELLER))
        .extracting(DocumentView::kind)
        .contains("SELLER_TERMS");
    assertThat(policies.current(PolicyService.Audience.CUSTOMER))
        .extracting(DocumentView::kind)
        .doesNotContain("SELLER_TERMS");
  }

  @Test
  void duplicateVersionIsConflict() {
    publish("MARKETING", "2.0.0", false);

    assertThatThrownBy(() -> publish("MARKETING", "2.0.0", false))
        .isInstanceOf(ApiException.class)
        .hasMessageContaining("already published");
  }

  @Test
  void deletionIsSoftThenPiiClearedAfterRetention() {
    long user = user();
    DeletionView view = deletion.request(user);

    assertThat(view.piiPurgeAfter()).isEqualTo(RetentionPolicy.purgeAfter(T0, 60));
    assertThatThrownBy(() -> deletion.request(user)).isInstanceOf(ApiException.class);
    assertThat(subjects.anonymizeDue(T0, 500)).isZero();

    assertThat(subjects.anonymizeDue(view.piiPurgeAfter(), 500)).isGreaterThanOrEqualTo(1);
    String status =
        jdbc.sql("SELECT status FROM users WHERE id = :id")
            .param("id", user)
            .query(String.class)
            .single();
    assertThat(status).isEqualTo("DELETED");
    assertThat(
            jdbc.sql("SELECT anonymized_at IS NOT NULL FROM users WHERE id = :id")
                .param("id", user)
                .query(Boolean.class)
                .single())
        .isTrue();
  }

  @Test
  void aiCrossRegionStaysBlockedUntilDisclosed() {
    assertThat(transfers.crossRegionAiAllowed()).isFalse();

    transfers.disclose(TransferRegister.AI_VENDOR, "CONTRACT-1");

    assertThat(transfers.crossRegionAiAllowed()).isTrue();
    assertThatThrownBy(() -> transfers.disclose(TransferRegister.AI_VENDOR, "CONTRACT-2"))
        .isInstanceOf(ApiException.class);
  }

  private static DocumentView publish(String kind, String version) {
    return publish(kind, version, true);
  }

  private static DocumentView publish(String kind, String version, boolean required) {
    return publishAt(kind, version, required, T0.minusSeconds(60));
  }

  /** Later effective dates make a newer version win the current-document query. */
  private static DocumentView publishAt(
      String kind, String version, boolean required, Instant effectiveAt) {
    return policies.publish(
        UUID.randomUUID(),
        new PublishRequest(kind, version, "Title", "Body", required, effectiveAt));
  }

  private static long user() {
    return jdbc.sql("INSERT INTO users (phone, public_id) VALUES (:p, :u) RETURNING id")
        .param("p", "+8210" + System.nanoTime())
        .param("u", UUID.randomUUID())
        .query(Long.class)
        .single();
  }
}
