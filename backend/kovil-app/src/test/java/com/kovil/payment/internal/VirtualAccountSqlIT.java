package com.kovil.payment.internal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.kovil.payment.api.VirtualAccount;
import com.kovil.shared.id.Ids;
import com.kovil.testing.PostgresIntegrationTest;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.UUID;
import javax.sql.DataSource;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.jdbc.datasource.DriverManagerDataSource;

/**
 * Needs Docker (CI). Covers V38: waiting state SQL, expiry lookup, and the VA completeness check.
 */
class VirtualAccountSqlIT extends PostgresIntegrationTest {

  private static final long AMOUNT = 50_000L;
  private static JdbcClient jdbc;
  private static PaymentRepository repository;

  @BeforeAll
  static void setUp() {
    Flyway.configure()
        .dataSource(POSTGRES.getJdbcUrl(), POSTGRES.getUsername(), POSTGRES.getPassword())
        .locations("classpath:db/migration")
        .load()
        .migrate();
    DataSource dataSource =
        new DriverManagerDataSource(
            POSTGRES.getJdbcUrl(), POSTGRES.getUsername(), POSTGRES.getPassword());
    jdbc = JdbcClient.create(dataSource);
    repository = new PaymentRepository(jdbc);
  }

  @Test
  void lapsedAccountIsFoundOnceThenFailedAndNotFoundAgain() {
    UUID intentId = seedIntent(Instant.now().minus(1, ChronoUnit.MINUTES));
    // timestamptz keeps microseconds only; an unrounded Instant can never round-trip equal.
    VirtualAccount va =
        new VirtualAccount(
            "088", "110-1", Instant.now().minusSeconds(60).truncatedTo(ChronoUnit.MICROS));

    assertThat(repository.markIntentWaitingForDeposit(intentId, "pk_va_1", va)).isTrue();
    assertThat(repository.findVirtualAccount(intentId)).contains(va);
    assertThat(repository.findExpiredVirtualAccounts(100))
        .extracting(PaymentRepository.Intent::id)
        .contains(intentId);

    assertThat(repository.markIntentFailed(intentId, "VBANK_EXPIRED")).isTrue();
    assertThat(repository.markIntentFailed(intentId, "VBANK_EXPIRED")).isFalse();
    assertThat(repository.findExpiredVirtualAccounts(100))
        .extracting(PaymentRepository.Intent::id)
        .doesNotContain(intentId);
  }

  @Test
  void depositConfirmsWaitingIntentAndStoresEasyPayProvider() {
    UUID intentId = seedIntent(Instant.now().plus(1, ChronoUnit.DAYS));
    VirtualAccount va = new VirtualAccount("088", "110-2", Instant.now().plusSeconds(86_400));
    repository.markIntentWaitingForDeposit(intentId, "pk_va_2", va);

    assertThat(repository.markIntentConfirmed(intentId, "pk_va_2")).isTrue();
    assertThat(repository.markIntentConfirmed(intentId, "pk_va_2")).isFalse();
    assertThat(
            repository.insertPayment(
                new PaymentRepository.Payment(
                    Ids.newUuidV7(),
                    intentId,
                    "pk_va_2",
                    AMOUNT,
                    "APPROVED",
                    "VBANK",
                    null,
                    "토스페이")))
        .isTrue();
    assertThat(
            jdbc.sql("SELECT easy_pay_provider FROM payment WHERE intent_id = :i")
                .param("i", intentId)
                .query(String.class)
                .single())
        .isEqualTo("토스페이");
  }

  @Test
  void waitingStateRequiresAnIssuedAccount() {
    UUID intentId = seedIntent(Instant.now().plus(1, ChronoUnit.DAYS));

    assertThatThrownBy(
            () ->
                jdbc.sql("UPDATE payment_intent SET state = 'WAITING_FOR_DEPOSIT' WHERE id = :i")
                    .param("i", intentId)
                    .update())
        .isInstanceOf(DataIntegrityViolationException.class);
  }

  private static UUID seedIntent(Instant expiresAt) {
    UUID orderId = Ids.newUuidV7();
    long buyer =
        jdbc.sql("INSERT INTO users (phone) VALUES (:p) RETURNING id")
            .param("p", "+8211" + System.nanoTime() % 100_000_000L)
            .query(Long.class)
            .single();
    jdbc.sql(
            """
            INSERT INTO orders (id, buyer_id, order_no, status, items_krw, discount_krw,
                                shipping_krw, total_krw, currency, address_id, reservation_expires_at)
            VALUES (:id, :b, :no, 'PENDING_PAYMENT', :amt, 0, 0, :amt, 'KRW', :addr,
                    now() + interval '15 minutes')
            """)
        .param("id", orderId)
        .param("b", buyer)
        .param("addr", Ids.newUuidV7())
        .param("no", "KV-VA-" + orderId)
        .param("amt", AMOUNT)
        .update();
    UUID intentId = Ids.newUuidV7();
    repository.insertIntent(intentId, orderId, buyer, AMOUNT, expiresAt);
    jdbc.sql("UPDATE payment_intent SET state = 'CONFIRMING' WHERE id = :i")
        .param("i", intentId)
        .update();
    return intentId;
  }
}
