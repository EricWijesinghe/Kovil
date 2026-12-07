package com.kovil.payment.internal;

import com.kovil.payment.api.PaymentApi;
import com.kovil.payment.api.PaymentGateway;
import com.kovil.payment.api.PaymentGatewayUnavailableException;
import com.kovil.payment.api.PaymentReceipt;
import com.kovil.payment.api.PaymentRejectedException;
import com.kovil.payment.internal.PaymentRepository.Intent;
import com.kovil.payment.internal.PaymentRepository.Payment;
import com.kovil.shared.id.Ids;
import com.kovil.shared.web.ApiException;
import com.kovil.shared.web.ErrorCode;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Order-facing API: opens intents at checkout and refunds on cancellation. */
@Service
class PaymentApiImpl implements PaymentApi {

  /** Stock reservation TTL is 15 min (roadmap P3 exit); the intent expires with it. */
  static final Duration INTENT_TTL = Duration.ofMinutes(15);

  private final PaymentRepository repository;
  private final PaymentTransitions transitions;
  private final PaymentGateway gateway;
  private final Clock clock;

  PaymentApiImpl(
      PaymentRepository repository,
      PaymentTransitions transitions,
      PaymentGateway gateway,
      Clock clock) {
    this.repository = repository;
    this.transitions = transitions;
    this.gateway = gateway;
    this.clock = clock;
  }

  @Override
  @Transactional
  public void openIntent(UUID orderId, long buyerId, long amountKrw) {
    repository.insertIntent(
        Ids.newUuidV7(), orderId, buyerId, amountKrw, Instant.now(clock).plus(INTENT_TTL));
  }

  @Override
  @Transactional(readOnly = true)
  public List<PaymentReceipt> receiptsForOrder(long buyerId, UUID orderId) {
    if (!repository.intentOwnedBy(orderId, buyerId)) {
      throw new ApiException(HttpStatus.NOT_FOUND, ErrorCode.NOT_FOUND, "Not found");
    }
    return repository.receipts(orderId);
  }

  @Override
  @Transactional
  public void cancelForOrder(UUID orderId, String reason) {
    repository.findIntentByOrder(orderId).ifPresent(intent -> closeOrRefund(intent, reason));
  }

  private void closeOrRefund(Intent intent, String reason) {
    switch (intent.state()) {
      case "CREATED" -> transitions.markExpired(intent);
      case "CONFIRMED" -> refund(intent, reason);
      case "WAITING_FOR_DEPOSIT" -> transitions.markFailed(intent, "ORDER_CANCELED");
      case "CONFIRMING" ->
          throw new ApiException(
              HttpStatus.CONFLICT, PaymentErrors.PAYMENT_IN_PROGRESS, "payment is being confirmed");
      default -> {
        // FAILED or EXPIRED: nothing was charged.
      }
    }
  }

  /**
   * Cancels only the unrefunded remainder at Toss, with the payment id as the cancel
   * Idempotency-Key. The row lock serializes against partial refunds; no-op when nothing remains.
   */
  private void refund(Intent intent, String reason) {
    Payment payment = confirmedPayment(intent);
    long remaining = repository.lockRemainingKrw(payment.id()).orElse(0L);
    if (remaining <= 0) {
      return; // already canceled or fully refunded
    }
    if (!repository.addRefunded(payment.id(), remaining)) {
      throw new IllegalStateException("refund race on payment " + payment.id());
    }
    cancelAtGateway(payment, reason, remaining, payment.id());
    transitions.markCanceled(payment.id());
  }

  @Override
  @Transactional
  public void refundPartial(UUID orderId, long amountKrw, String reason, UUID refundKey) {
    Intent intent =
        repository
            .findIntentByOrder(orderId)
            .orElseThrow(() -> new IllegalStateException("no payment intent for " + orderId));
    if (!"CONFIRMED".equals(intent.state())) {
      throw new IllegalStateException("partial refund on unconfirmed intent " + orderId);
    }
    Payment payment = confirmedPayment(intent);
    if (amountKrw <= 0 || amountKrw > payment.amountKrw()) {
      throw new IllegalArgumentException("refund amount out of range: " + amountKrw);
    }
    if (!repository.insertRefundIfAbsent(refundKey, payment.id(), amountKrw)) {
      return; // replayed refund key: already applied
    }
    if (!repository.addRefunded(payment.id(), amountKrw)) {
      throw new ApiException(
          HttpStatus.CONFLICT,
          PaymentErrors.REFUND_EXCEEDS_CAPTURED,
          "refund exceeds captured amount");
    }
    cancelAtGateway(payment, reason, amountKrw, refundKey);
  }

  private Payment confirmedPayment(Intent intent) {
    return repository
        .findPaymentByIntent(intent.id())
        .orElseThrow(() -> new IllegalStateException("confirmed intent without payment"));
  }

  private void cancelAtGateway(Payment payment, String reason, long amountKrw, UUID key) {
    try {
      gateway.cancel(payment.tossPaymentKey(), reason, amountKrw, key);
    } catch (PaymentRejectedException e) {
      throw new ApiException(
          HttpStatus.CONFLICT, PaymentErrors.PAYMENT_CANCEL_REJECTED, e.getMessage());
    } catch (PaymentGatewayUnavailableException e) {
      throw new ApiException(
          HttpStatus.BAD_GATEWAY, PaymentErrors.TOSS_UNAVAILABLE, "payment provider unavailable");
    }
  }
}
