package com.kovil.payment.internal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

import com.kovil.audit.AuditWriter;
import com.kovil.payment.api.GatewayPayment;
import com.kovil.payment.api.PaymentEvents.PaymentConfirmed;
import com.kovil.payment.api.PaymentGateway;
import com.kovil.shared.id.Ids;
import com.kovil.testing.PostgresIntegrationTest;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Optional;
import java.util.UUID;
import javax.sql.DataSource;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.dao.DataAccessException;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import tools.jackson.databind.json.JsonMapper;

/**
 * Needs Docker (CI). Needs V10 and V11 (orders) applied first; the seed rows below use the V11
 * column names from docs/P3-allocation.md and must be re-checked when V11 lands.
 */
class PaymentReplayIT extends PostgresIntegrationTest {

  private static final long AMOUNT = 50_000L;
  private static final String PAYMENT_KEY = "pk_test_replay_1";
  private static final String WEBHOOK_BODY =
      """
      {"eventType":"PAYMENT_STATUS_CHANGED","createdAt":"2026-12-07T10:00:00+09:00",
       "data":{"paymentKey":"%s","orderId":"%s","status":"DONE"}}
      """;

  private static JdbcClient jdbc;
  private static PaymentRepository repository;
  private static ApplicationEventPublisher events;
  private static TossWebhookService webhooks;
  private static UUID nextOrder;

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
    events = mock(ApplicationEventPublisher.class);
    var transitions = new PaymentTransitions(repository, mock(AuditWriter.class), events);
    PaymentGateway gateway = new FixedGateway();
    var reconciler = new PaymentReconciler(repository, transitions, gateway);
    webhooks =
        new TossWebhookService(
            gateway, new WebhookInboxRepository(jdbc), reconciler, JsonMapper.shared());
  }

  @Test
  void threeReplaysOfTheSameWebhookChangeStateOnce() {
    UUID orderId = seedOrder();
    repository.insertIntent(
        Ids.newUuidV7(), orderId, seedUser(), AMOUNT, Instant.now().plus(15, ChronoUnit.MINUTES));
    nextOrder = orderId;
    byte[] body = WEBHOOK_BODY.formatted(PAYMENT_KEY, orderId).getBytes(StandardCharsets.UTF_8);

    webhooks.receive(body, "sig");
    webhooks.receive(body, "sig");
    webhooks.receive(body, "sig");

    assertThat(countPayments(orderId)).isEqualTo(1);
    verify(events, times(1)).publishEvent(any(PaymentConfirmed.class));
  }

  @Test
  void databaseRejectsPaymentWhoseAmountDiffersFromIntent() {
    UUID orderId = seedOrder();
    UUID intentId = Ids.newUuidV7();
    repository.insertIntent(
        intentId, orderId, seedUser(), AMOUNT, Instant.now().plus(15, ChronoUnit.MINUTES));

    assertThatThrownBy(
            () ->
                repository.insertPayment(
                    new PaymentRepository.Payment(
                        Ids.newUuidV7(), intentId, "pk_bad", AMOUNT - 1, "APPROVED", "CARD", null)))
        .isInstanceOf(DataAccessException.class)
        .hasMessageContaining("differs");
  }

  private static long countPayments(UUID orderId) {
    return jdbc.sql(
            "SELECT count(*) FROM payment p JOIN payment_intent i ON i.id = p.intent_id"
                + " WHERE i.order_id = :o")
        .param("o", orderId)
        .query(Long.class)
        .single();
  }

  private static long seedUser() {
    return jdbc.sql("INSERT INTO users (phone) VALUES (:p) RETURNING id")
        .param("p", "+8210" + System.nanoTime() % 100_000_000L)
        .query(Long.class)
        .single();
  }

  private static UUID seedOrder() {
    UUID id = Ids.newUuidV7();
    jdbc.sql(
            """
            INSERT INTO orders (id, buyer_id, order_no, status, items_krw, discount_krw,
                                shipping_krw, total_krw, currency, address_id, reservation_expires_at)
            VALUES (:id, :b, :no, 'PENDING_PAYMENT', :amt, 0, 0, :amt, 'KRW', :addr,
                    now() + interval '15 minutes')
            """)
        .param("id", id)
        .param("b", seedUser())
        .param("addr", Ids.newUuidV7())
        .param("no", "KV-T-" + id.toString().substring(0, 8))
        .param("amt", AMOUNT)
        .update();
    return id;
  }

  /** Returns an approved DONE payment for the order set by the test, mirroring the re-fetch. */
  private static final class FixedGateway implements PaymentGateway {

    @Override
    public GatewayPayment confirm(String paymentKey, UUID orderId, long amountKrw, UUID key) {
      throw new UnsupportedOperationException("not used");
    }

    @Override
    public GatewayPayment fetchByPaymentKey(String paymentKey) {
      return new GatewayPayment(paymentKey, nextOrder, "DONE", AMOUNT, "CARD", Instant.now());
    }

    @Override
    public Optional<GatewayPayment> fetchByOrderId(UUID orderId) {
      return Optional.empty();
    }

    @Override
    public GatewayPayment cancel(String paymentKey, String reason, long amountKrw, UUID key) {
      throw new UnsupportedOperationException("not used");
    }

    @Override
    public boolean verifyWebhookSignature(byte[] rawBody, String signatureHeader) {
      return true;
    }
  }
}
