package com.kovil.payment.internal;

import com.kovil.payment.api.PaymentApi;
import com.kovil.payment.api.PaymentGateway;
import com.kovil.payment.api.PaymentGatewayUnavailableException;
import com.kovil.payment.api.PaymentRejectedException;
import com.kovil.payment.internal.PaymentRepository.Intent;
import com.kovil.payment.internal.PaymentRepository.Payment;
import com.kovil.shared.id.Ids;
import com.kovil.shared.web.ApiException;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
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
  public void cancelForOrder(UUID orderId, String reason) {
    repository.findIntentByOrder(orderId).ifPresent(intent -> closeOrRefund(intent, reason));
  }

  private void closeOrRefund(Intent intent, String reason) {
    switch (intent.state()) {
      case "CREATED" -> transitions.markExpired(intent);
      case "CONFIRMED" -> refund(intent, reason);
      case "CONFIRMING" ->
          throw new ApiException(
              HttpStatus.CONFLICT, PaymentErrors.PAYMENT_IN_PROGRESS, "payment is being confirmed");
      default -> {
        // FAILED or EXPIRED: nothing was charged.
      }
    }
  }

  /** Full cancel at Toss with the payment id as the cancel Idempotency-Key. Retry-safe. */
  private void refund(Intent intent, String reason) {
    Payment payment =
        repository
            .findPaymentByIntent(intent.id())
            .orElseThrow(() -> new IllegalStateException("confirmed intent without payment"));
    if ("CANCELED".equals(payment.status())) {
      return;
    }
    try {
      gateway.cancel(payment.tossPaymentKey(), reason, payment.id());
    } catch (PaymentRejectedException e) {
      throw new ApiException(
          HttpStatus.CONFLICT, PaymentErrors.PAYMENT_CANCEL_REJECTED, e.getMessage());
    } catch (PaymentGatewayUnavailableException e) {
      throw new ApiException(
          HttpStatus.BAD_GATEWAY, PaymentErrors.TOSS_UNAVAILABLE, "payment provider unavailable");
    }
    transitions.markCanceled(payment.id());
  }
}
