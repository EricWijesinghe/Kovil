package com.kovil.payment.internal;

import com.kovil.payment.api.PaymentApi;
import com.kovil.payment.api.PaymentReceipt;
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
import org.springframework.context.ApplicationEventPublisher;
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
  private final ApplicationEventPublisher events;
  private final Clock clock;

  PaymentApiImpl(
      PaymentRepository repository,
      PaymentTransitions transitions,
      ApplicationEventPublisher events,
      Clock clock) {
    this.repository = repository;
    this.transitions = transitions;
    this.events = events;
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
    reserve(payment, Ids.newUuidV7(), remaining, reason);
  }

  /** Reserves the refund in this transaction; the PG call runs after commit (see settler). */
  private void reserve(Payment payment, UUID refundId, long amountKrw, String reason) {
    if (!repository.addRefunded(payment.id(), amountKrw, 0L)) {
      throw new ApiException(
          HttpStatus.CONFLICT,
          PaymentErrors.REFUND_EXCEEDS_CAPTURED,
          "refund exceeds captured amount");
    }
    repository.insertPendingRefund(refundId, payment.id(), amountKrw, reason);
    events.publishEvent(new RefundReserved(refundId));
  }

  @Override
  @Transactional
  public void refundPartial(
      UUID orderId, long amountKrw, long retainedKrw, String reason, UUID refundKey) {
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
    if (!repository.insertPendingRefund(refundKey, payment.id(), amountKrw, reason)) {
      return; // replayed refund key: already reserved or settled
    }
    if (!repository.addRefunded(payment.id(), amountKrw, retainedKrw)) {
      throw new ApiException(
          HttpStatus.CONFLICT,
          PaymentErrors.REFUND_EXCEEDS_CAPTURED,
          "refund exceeds captured amount");
    }
    events.publishEvent(new RefundReserved(refundKey));
  }

  private Payment confirmedPayment(Intent intent) {
    return repository
        .findPaymentByIntent(intent.id())
        .orElseThrow(() -> new IllegalStateException("confirmed intent without payment"));
  }
}
