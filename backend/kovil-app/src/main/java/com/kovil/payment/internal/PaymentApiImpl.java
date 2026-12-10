package com.kovil.payment.internal;

import com.kovil.payment.api.CancellationCertificate;
import com.kovil.payment.api.PaymentApi;
import com.kovil.payment.api.PaymentReceipt;
import com.kovil.payment.api.RefundAccount;
import com.kovil.payment.api.RefundAccountCodec;
import com.kovil.payment.api.TossCheckoutParams;
import com.kovil.payment.internal.PaymentRepository.Intent;
import com.kovil.payment.internal.PaymentRepository.Payment;
import com.kovil.shared.crypto.FieldCipher;
import com.kovil.shared.id.Ids;
import com.kovil.shared.web.ApiException;
import com.kovil.shared.web.ErrorCode;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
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
  private final FieldCipher cipher;
  private final Clock clock;
  private final TossCheckoutParamsFactory checkoutParams;

  PaymentApiImpl(
      PaymentRepository repository,
      PaymentTransitions transitions,
      ApplicationEventPublisher events,
      FieldCipher cipher,
      Clock clock,
      TossCheckoutParamsFactory checkoutParams) {
    this.repository = repository;
    this.transitions = transitions;
    this.events = events;
    this.cipher = cipher;
    this.clock = clock;
    this.checkoutParams = checkoutParams;
  }

  @Override
  @Transactional
  public TossCheckoutParams openIntent(
      UUID orderId, long buyerId, long amountKrw, String orderName) {
    TossCheckoutParams params = checkoutParams.build(orderId, buyerId, amountKrw, orderName);
    repository.insertIntent(
        Ids.newUuidV7(), orderId, buyerId, amountKrw, Instant.now(clock).plus(INTENT_TTL));
    return params;
  }

  @Override
  @Transactional(readOnly = true)
  public TossCheckoutParams resumeParams(
      UUID orderId, long buyerId, long amountKrw, String orderName) {
    return checkoutParams.build(orderId, buyerId, amountKrw, orderName);
  }

  @Override
  @Transactional(readOnly = true)
  public boolean resumable(UUID orderId) {
    return repository
        .findIntentByOrder(orderId)
        .filter(intent -> "CREATED".equals(intent.state()))
        .filter(intent -> intent.expiresAt().isAfter(Instant.now(clock)))
        .isPresent();
  }

  @Override
  @Transactional
  public void extendIntent(UUID orderId, Instant until) {
    repository.extendIntent(orderId, until);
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
  @Transactional(readOnly = true)
  public Optional<CancellationCertificate> cancellationCertificate(long buyerId, UUID orderId) {
    if (!repository.intentOwnedBy(orderId, buyerId)) {
      throw new ApiException(HttpStatus.NOT_FOUND, ErrorCode.NOT_FOUND, "Not found");
    }
    return repository.cancellationCertificate(orderId);
  }

  @Override
  @Transactional(readOnly = true)
  public Optional<CancellationCertificate> latestCancellation(UUID orderId) {
    return repository.cancellationCertificate(orderId);
  }

  @Override
  @Transactional(readOnly = true)
  public List<PaymentReceipt> receiptsForStaff(UUID orderId) {
    return repository.receipts(orderId);
  }

  @Override
  @Transactional
  public void cancelForOrder(UUID orderId, String reason) {
    cancelForOrder(orderId, reason, null);
  }

  @Override
  @Transactional
  public void cancelForOrder(UUID orderId, String reason, RefundAccount refundAccount) {
    repository
        .findIntentByOrder(orderId)
        .ifPresent(intent -> closeOrRefund(intent, reason, refundAccount));
  }

  @Override
  @Transactional(readOnly = true)
  public boolean refundAccountRequired(UUID orderId) {
    return repository.openVirtualAccountPayment(orderId);
  }

  private void closeOrRefund(Intent intent, String reason, RefundAccount refundAccount) {
    switch (intent.state()) {
      case "CREATED" -> transitions.markExpired(intent);
      case "CONFIRMED" -> refund(intent, reason, refundAccount);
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
  private void refund(Intent intent, String reason, RefundAccount refundAccount) {
    Payment payment = confirmedPayment(intent);
    long remaining = repository.lockRemainingKrw(payment.id()).orElse(0L);
    if (remaining <= 0) {
      return; // already canceled or fully refunded
    }
    // Only a virtual-account payment is refunded to an account; card cancels never send one.
    RefundAccount sent = "VBANK".equals(payment.method()) ? refundAccount : null;
    reserve(payment, Ids.newUuidV7(), remaining, reason, sent);
  }

  /** Reserves the refund in this transaction; the PG call runs after commit (see settler). */
  private void reserve(
      Payment payment, UUID refundId, long amountKrw, String reason, RefundAccount account) {
    if (!repository.addRefunded(payment.id(), amountKrw, 0L)) {
      throw new ApiException(
          HttpStatus.CONFLICT,
          PaymentErrors.REFUND_EXCEEDS_CAPTURED,
          "refund exceeds captured amount");
    }
    repository.insertPendingRefund(
        refundId, payment.id(), amountKrw, reason, RefundAccountCodec.seal(cipher, account));
    events.publishEvent(new RefundReserved(refundId));
  }

  @Override
  @Transactional
  public void refundPartial(
      UUID orderId,
      long amountKrw,
      long retainedKrw,
      String reason,
      UUID refundKey,
      RefundAccount refundAccount) {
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
    boolean virtualAccount = "VBANK".equals(payment.method());
    if (virtualAccount && refundAccount == null) {
      throw new ApiException(
          HttpStatus.UNPROCESSABLE_CONTENT,
          ErrorCode.VALIDATION_FAILED,
          "refundAccount is required to refund a virtual-account payment");
    }
    RefundAccount sent = virtualAccount ? refundAccount : null;
    if (!repository.insertPendingRefund(
        refundKey, payment.id(), amountKrw, reason, RefundAccountCodec.seal(cipher, sent))) {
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
