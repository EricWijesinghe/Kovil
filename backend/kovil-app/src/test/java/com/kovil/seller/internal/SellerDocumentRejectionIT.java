package com.kovil.seller.internal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;

import com.kovil.audit.AuditRepository;
import com.kovil.audit.AuditWriter;
import com.kovil.seller.api.SellerDtos.Address;
import com.kovil.seller.api.SellerDtos.AdminApplicationView;
import com.kovil.seller.api.SellerDtos.ApplicationDocument;
import com.kovil.seller.api.SellerDtos.ApplicationDraft;
import com.kovil.seller.api.SellerDtos.ApplicationView;
import com.kovil.shared.crypto.BlindIndex;
import com.kovil.shared.crypto.CryptoProperties;
import com.kovil.shared.crypto.FieldCipher;
import com.kovil.shared.crypto.LocalDataKeyProvider;
import com.kovil.shared.security.Actor;
import com.kovil.shared.security.Role;
import com.kovil.shared.web.ApiException;
import com.kovil.testing.PostgresIntegrationTest;
import java.time.Clock;
import java.util.Base64;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicLong;
import javax.sql.DataSource;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.jdbc.datasource.DriverManagerDataSource;

/**
 * Needs Docker (CI). S-02 / A-02 end to end on Postgres: a reviewer rejects one document, the
 * applicant sees the reason next to that slot, re-uploads (clearing it) and reapplies.
 */
class SellerDocumentRejectionIT extends PostgresIntegrationTest {

  private static final String KEY = Base64.getEncoder().encodeToString(new byte[32]);
  private static final AtomicLong PHONE_SEQ = new AtomicLong(500_000);
  private static final AtomicLong REG_SEQ = new AtomicLong();
  private static final String REASON = "통신판매업 신고증의 상호가 사업자등록증과 달라요.";

  private static JdbcClient jdbc;
  private static SellerRepository repo;
  private static SellerService service;
  private static SellerDocumentReviewService review;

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
    CryptoProperties props = new CryptoProperties(KEY, KEY);
    SellerCrypto crypto =
        new SellerCrypto(new FieldCipher(new LocalDataKeyProvider(props)), new BlindIndex(props));
    repo = new SellerRepository(jdbc);
    AuditWriter audit = new AuditWriter(new AuditRepository(jdbc), Clock.systemUTC());
    service =
        new SellerService(repo, crypto, event -> {}, mock(StoreSettingsRepository.class), audit);
    review = new SellerDocumentReviewService(repo, audit, service);
  }

  @Test
  void rejectedDocumentShowsItsReasonUntilReuploadedThenReapplyWorks() {
    long user = insertUser();
    Actor reviewer = new Actor(insertUser(), Set.of(Role.ADMIN));
    String regNo = regNo();
    ApplicationView first = service.apply(user, draft(regNo));
    repo.upsertDocument(user, "BUSINESS_REG", UUID.randomUUID());
    repo.upsertDocument(user, "SALES_REG", UUID.randomUUID());

    AdminApplicationView rejected = review.reject(reviewer, first.id(), "SALES_REG", REASON);

    assertThat(rejected.status()).isEqualTo("REJECTED");
    assertThat(rejected.reviewNote()).isEqualTo(REASON);
    assertThat(rejected.documents())
        .containsExactly(
            new ApplicationDocument("BUSINESS_REG", "UPLOADED", null),
            new ApplicationDocument("SALES_REG", "REJECTED", REASON));
    ApplicationView mine = service.myApplication(user);
    assertThat(mine.status()).isEqualTo("REJECTED");
    assertThat(mine.documents()).contains(new ApplicationDocument("SALES_REG", "REJECTED", REASON));
    assertThat(auditRows(first.id())).isEqualTo(1);

    // A second document on the same (latest, rejected) application.
    review.reject(reviewer, first.id(), "BUSINESS_REG", "흐려서 읽을 수 없어요.");
    assertThat(auditRows(first.id())).isEqualTo(2);
    assertThat(service.myApplication(user).reviewNote()).isEqualTo(REASON);

    assertThatThrownBy(() -> service.apply(user, draft(regNo)))
        .isInstanceOfSatisfying(
            ApiException.class,
            e -> assertThat(e.code()).isEqualTo(SellerErrors.DOCUMENT_REJECTED));
    assertThat(DocumentUploadGate.accepts(repo, user)).isTrue();

    repo.upsertDocument(user, "SALES_REG", UUID.randomUUID());
    repo.upsertDocument(user, "BUSINESS_REG", UUID.randomUUID());
    assertThat(repo.documentsOf(user))
        .containsExactly(
            new ApplicationDocument("BUSINESS_REG", "UPLOADED", null),
            new ApplicationDocument("SALES_REG", "UPLOADED", null));
    // Nothing left to fix: uploads close again until the applicant reapplies.
    assertThat(DocumentUploadGate.accepts(repo, user)).isFalse();

    ApplicationView second = service.apply(user, draft(regNo));
    assertThat(second.status()).isEqualTo("REQUESTED");
    assertThat(second.documents()).extracting(ApplicationDocument::status).containsOnly("UPLOADED");

    // The superseded application can no longer be reviewed.
    assertThatThrownBy(() -> review.reject(reviewer, first.id(), "SALES_REG", REASON))
        .isInstanceOfSatisfying(
            ApiException.class,
            e -> assertThat(e.code()).isEqualTo(SellerErrors.ILLEGAL_TRANSITION));
  }

  @Test
  void documentThatWasNeverUploadedIsNotFoundAndLeavesTheApplicationOpen() {
    long user = insertUser();
    Actor reviewer = new Actor(insertUser(), Set.of(Role.STAFF));
    ApplicationView app = service.apply(user, draft(regNo()));
    repo.upsertDocument(user, "BUSINESS_REG", UUID.randomUUID());

    assertThatThrownBy(() -> review.reject(reviewer, app.id(), "SALES_REG", REASON))
        .isInstanceOfSatisfying(
            ApiException.class, e -> assertThat(e.status().value()).isEqualTo(404));

    assertThat(service.myApplication(user).status()).isEqualTo("REQUESTED");
    assertThat(auditRows(app.id())).isZero();
  }

  @Test
  void approvedApplicationRejectsDocumentRejection() {
    long user = insertUser();
    Actor reviewer = new Actor(insertUser(), Set.of(Role.ADMIN));
    ApplicationView app = service.apply(user, draft(regNo()));
    repo.upsertDocument(user, "BUSINESS_REG", UUID.randomUUID());
    service.approve(app.id(), reviewer.userId());

    assertThatThrownBy(() -> review.reject(reviewer, app.id(), "BUSINESS_REG", REASON))
        .isInstanceOfSatisfying(
            ApiException.class,
            e -> assertThat(e.code()).isEqualTo(SellerErrors.ILLEGAL_TRANSITION));
    assertThat(repo.documentsOf(user))
        .extracting(ApplicationDocument::status)
        .containsOnly("UPLOADED");
  }

  private static int auditRows(UUID applicationId) {
    return jdbc.sql(
            "SELECT count(*) FROM audit_log WHERE action = 'seller.document.reject'"
                + " AND target_type = 'seller_application' AND target_id = :t")
        .param("t", applicationId.toString())
        .query(Integer.class)
        .single();
  }

  private static ApplicationDraft draft(String regNo) {
    return new ApplicationDraft(
        "CORP",
        "Kovil Docs",
        regNo,
        null,
        "Hong Gil-dong",
        "010-0000-0000",
        new Address("Teheran-ro 1", "2F", "06234"));
  }

  /** A fresh checksum-valid business registration number per test (profiles are unique by it). */
  private static String regNo() {
    long serial = 10_000 + REG_SEQ.incrementAndGet();
    String body = "12481" + String.format("%04d", serial % 10_000);
    return body + checkDigit(body);
  }

  private static int checkDigit(String nine) {
    int[] weights = {1, 3, 7, 1, 3, 7, 1, 3, 5};
    int sum = 0;
    for (int i = 0; i < 9; i++) {
      sum += (nine.charAt(i) - '0') * weights[i];
    }
    sum += ((nine.charAt(8) - '0') * 5) / 10;
    return (10 - sum % 10) % 10;
  }

  private static long insertUser() {
    return jdbc.sql("INSERT INTO users (phone) VALUES (:p) RETURNING id")
        .param("p", String.format("+82109%08d", PHONE_SEQ.incrementAndGet()))
        .query(Long.class)
        .single();
  }
}
