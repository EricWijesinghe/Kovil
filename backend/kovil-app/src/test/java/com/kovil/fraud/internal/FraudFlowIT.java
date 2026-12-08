package com.kovil.fraud.internal;

import static org.assertj.core.api.Assertions.assertThat;

import com.kovil.fraud.api.FraudAction;
import com.kovil.fraud.api.FraudDtos.AssessRequest;
import com.kovil.fraud.api.FraudDtos.AssessmentView;
import com.kovil.testing.PostgresIntegrationTest;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicLong;
import javax.sql.DataSource;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.jdbc.datasource.DriverManagerDataSource;

/** Needs Docker (CI). Runs V1..V61, then scores a seeded order and checks the review queue. */
class FraudFlowIT extends PostgresIntegrationTest {

  private static final String HASH = "a".repeat(64);
  private static final AtomicLong PHONE_SEQ = new AtomicLong();
  private static JdbcClient jdbc;
  private static FraudService fraud;
  private static ReviewService reviews;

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
    FraudRepository repo = new FraudRepository(jdbc);
    com.kovil.system.SettingsService settings =
        org.mockito.Mockito.mock(com.kovil.system.SettingsService.class);
    org.mockito.Mockito.when(settings.resolveBool(org.mockito.ArgumentMatchers.anyString()))
        .thenReturn(true);
    org.mockito.Mockito.when(settings.resolveLong(org.mockito.ArgumentMatchers.anyString()))
        .thenAnswer(
            inv ->
                java.util.Map.of(
                        "fraud.rule.velocity_high.threshold", 5L,
                        "fraud.rule.velocity_elevated.threshold", 3L,
                        "fraud.rule.device_reuse_high.threshold", 3L,
                        "fraud.rule.device_reuse_elevated.threshold", 2L,
                        "fraud.rule.ip_reuse_high.threshold", 5L,
                        "fraud.review_score", 50L,
                        "fraud.block_score", 80L)
                    .get(inv.<String>getArgument(0)));
    org.mockito.Mockito.when(settings.resolveDecimal(org.mockito.ArgumentMatchers.anyString()))
        .thenReturn(1.0);
    fraud = new FraudService(repo, settings);
    reviews = new ReviewService(repo);
  }

  @Test
  void sharedDeviceAcrossBuyersOpensReviewItemOnce() {
    AssessRequest firstOrder = seedOrder(insertUser(), 350_000L);
    AssessmentView firstView = fraud.assess(firstOrder);
    fraud.assess(seedOrder(insertUser(), 20_000L));
    fraud.assess(seedOrder(insertUser(), 20_000L));
    AssessmentView fourth = fraud.assess(seedOrder(insertUser(), 350_000L));

    assertThat(fourth.action()).isEqualTo(FraudAction.REVIEW);
    assertThat(fourth.signals()).contains("DEVICE_REUSE_HIGH", "NEW_ACCOUNT_HIGH_VALUE");
    assertThat(fraud.assess(firstOrder).id()).isEqualTo(firstView.id());
    Long openForOrder =
        jdbc.sql(
                "SELECT COUNT(*) FROM fraud_review r JOIN fraud_assessment a ON a.id = r.assessment_id"
                    + " WHERE a.order_id = :o")
            .param("o", fourth.orderId())
            .query(Long.class)
            .single();
    assertThat(openForOrder).isEqualTo(1L);
  }

  private AssessRequest seedOrder(long buyerId, long totalKrw) {
    UUID orderId = UUID.randomUUID();
    jdbc.sql(
            "INSERT INTO orders (id, order_no, buyer_id, address_id, status, items_krw, total_krw,"
                + " reservation_expires_at) VALUES (:id, :no, :buyer, :addr, 'PAID', :t, :t, now())")
        .param("id", orderId)
        .param("no", "T" + orderId.toString().replace("-", "").substring(0, 15))
        .param("buyer", buyerId)
        .param("addr", UUID.randomUUID())
        .param("t", totalKrw)
        .update();
    return new AssessRequest(orderId, HASH, HASH, "KR", "KR");
  }

  private static long insertUser() {
    return jdbc.sql("INSERT INTO users (phone) VALUES (:p) RETURNING id")
        .param("p", String.format("+82109%08d", PHONE_SEQ.incrementAndGet()))
        .query(Long.class)
        .single();
  }
}
