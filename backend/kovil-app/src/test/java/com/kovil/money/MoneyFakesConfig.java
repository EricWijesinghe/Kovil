package com.kovil.money;

import com.kovil.payment.api.GatewayPayment;
import com.kovil.payment.api.PaymentGateway;
import com.kovil.payment.api.PaymentGatewayUnavailableException;
import com.kovil.payment.api.RefundAccount;
import com.kovil.payment.api.VirtualAccount;
import com.kovil.settlement.api.PayoutGateway;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;

/** Replaces the Toss gateway. Approves card payments, issues virtual accounts, records cancels. */
@TestConfiguration(proxyBeanMethods = false)
class MoneyFakesConfig {

  @Bean
  @Primary
  FakeToss fakeToss() {
    return new FakeToss();
  }

  @Bean
  @Primary
  FakeTossPayout fakeTossPayout() {
    return new FakeTossPayout();
  }

  /** One Toss cancel as the PG received it. */
  record Cancel(String paymentKey, long amountKrw, UUID idempotencyKey, RefundAccount account) {}

  static final class FakeToss implements PaymentGateway {

    private final List<Cancel> cancels = new CopyOnWriteArrayList<>();
    private final Map<String, GatewayPayment> known = new ConcurrentHashMap<>();
    private final Map<UUID, VirtualAccount> accountsByOrder = new ConcurrentHashMap<>();

    List<Cancel> cancels() {
      return List.copyOf(cancels);
    }

    /** Forgets recorded cancels; accounts and known payments stay (tests use unique ids). */
    void clear() {
      cancels.clear();
    }

    /** The next confirm of this order answers WAITING_FOR_DEPOSIT with this account. */
    void issueVirtualAccount(UUID orderId, VirtualAccount account) {
      accountsByOrder.put(orderId, account);
    }

    /** The buyer deposited: the PG now reports the payment DONE with method VBANK. */
    void deposit(String paymentKey) {
      known.computeIfPresent(
          paymentKey,
          (key, p) ->
              new GatewayPayment(
                  key, p.orderId(), "DONE", p.totalAmountKrw(), "VBANK", Instant.now()));
    }

    @Override
    public GatewayPayment confirm(String paymentKey, UUID orderId, long amountKrw, UUID key) {
      VirtualAccount account = accountsByOrder.get(orderId);
      GatewayPayment payment =
          account == null
              ? new GatewayPayment(paymentKey, orderId, "DONE", amountKrw, "CARD", Instant.now())
              : new GatewayPayment(
                  paymentKey,
                  orderId,
                  "WAITING_FOR_DEPOSIT",
                  amountKrw,
                  "VBANK",
                  null,
                  null,
                  account);
      known.put(paymentKey, payment);
      return payment;
    }

    @Override
    public GatewayPayment fetchByPaymentKey(String paymentKey) {
      GatewayPayment payment = known.get(paymentKey);
      if (payment == null) {
        throw new PaymentGatewayUnavailableException("unknown payment key in fake", null);
      }
      return payment;
    }

    @Override
    public Optional<GatewayPayment> fetchByOrderId(UUID orderId) {
      return Optional.empty();
    }

    @Override
    public GatewayPayment cancel(String paymentKey, String reason, long amountKrw, UUID key) {
      return cancel(paymentKey, reason, amountKrw, key, null);
    }

    @Override
    public GatewayPayment cancel(
        String paymentKey, String reason, long amountKrw, UUID key, RefundAccount account) {
      cancels.add(new Cancel(paymentKey, amountKrw, key, account));
      return new GatewayPayment(paymentKey, null, "CANCELED", amountKrw, "CARD", Instant.now());
    }

    @Override
    public boolean verifyWebhookSignature(byte[] rawBody, String signatureHeader) {
      return true;
    }
  }

  /** Toss payout stand-in: accepts every submission and reports it completed on poll. */
  static final class FakeTossPayout implements PayoutGateway {

    private final List<Command> submitted = new CopyOnWriteArrayList<>();

    List<Command> submitted() {
      return List.copyOf(submitted);
    }

    @Override
    public Submission submit(Command command) {
      submitted.add(command);
      return new Submission(Outcome.SENT, "toss-payout-" + command.payoutId());
    }

    @Override
    public Status poll(UUID payoutId) {
      return Status.COMPLETED;
    }
  }
}
