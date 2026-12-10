package com.kovil.payment.internal;

import com.kovil.audit.AuditEvent;
import com.kovil.audit.AuditWriter;
import com.kovil.payment.api.GatewayPayment;
import com.kovil.payment.api.PaymentEvents.PaymentConfirmed;
import com.kovil.payment.api.PaymentEvents.PaymentFailed;
import com.kovil.payment.api.PaymentEvents.VirtualAccountIssued;
import com.kovil.payment.api.PaymentGateway;
import com.kovil.payment.api.PaymentRejectedException;
import com.kovil.payment.api.VirtualAccount;
import com.kovil.payment.internal.PaymentRepository.Intent;
import com.kovil.payment.internal.PaymentRepository.Payment;
import com.kovil.shared.id.Ids;
import com.kovil.shared.security.Role;
import java.nio.charset.StandardCharsets;
import java.util.UUID;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Short transactions for every local state change. Never called while a Toss HTTP call is open. */
@Service
class PaymentTransitions {

  private static final String TARGET_TYPE = "payment_intent";
  static final String VIRTUAL_ACCOUNT_EXPIRED = "VBANK_EXPIRED";

  private final PaymentRepository repository;
  private final AuditWriter audit;
  private final ApplicationEventPublisher events;
  private final PaymentGateway gateway;

  PaymentTransitions(
      PaymentRepository repository,
      AuditWriter audit,
      ApplicationEventPublisher events,
      PaymentGateway gateway) {
    this.repository = repository;
    this.audit = audit;
    this.events = events;
    this.gateway = gateway;
  }

  @Transactional
  boolean claim(UUID intentId) {
    return repository.claimIntent(intentId);
  }

  @Transactional
  void recordAmountMismatch(long buyerId, Intent intent, long requestedKrw) {
    audit.append(
        new AuditEvent(
            buyerId,
            Role.CUSTOMER,
            "payment.amount_mismatch",
            TARGET_TYPE,
            intent.id().toString(),
            null,
            null,
            "{\"expectedKrw\":" + intent.amountKrw() + ",\"requestedKrw\":" + requestedKrw + "}"));
  }

  @Transactional
  void markFailed(Intent intent, String code) {
    if (repository.markIntentFailed(intent.id(), code)) {
      events.publishEvent(new PaymentFailed(intent.orderId(), code));
    }
  }

  @Transactional
  void markExpired(Intent intent) {
    repository.markIntentExpired(intent.id());
  }

  @Transactional
  void markCanceled(UUID paymentId) {
    repository.markPaymentCanceled(paymentId);
  }

  /** Applies a PG state. Idempotent: replays of the same state change nothing. */
  @Transactional
  PaymentOutcome apply(Intent intent, GatewayPayment payment) {
    return switch (payment.status()) {
      case "DONE" -> recordApproved(intent, payment);
      case "CANCELED", "PARTIAL_CANCELED" -> recordCanceled(intent);
      case "WAITING_FOR_DEPOSIT" -> recordWaitingForDeposit(intent, payment);
      case "ABORTED", "EXPIRED" -> failFromPg(intent, payment.status());
      default -> PaymentOutcome.PENDING;
    };
  }

  private PaymentOutcome recordApproved(Intent intent, GatewayPayment payment) {
    if (payment.totalAmountKrw() != intent.amountKrw()) {
      recordPgMismatch(intent, payment.totalAmountKrw());
      cancelUnhonored(intent, payment, "AMOUNT_MISMATCH");
      return PaymentOutcome.AMOUNT_MISMATCH;
    }
    if (!repository.markIntentConfirmed(intent.id(), payment.paymentKey())) {
      return intentAlreadyClosed(intent, payment);
    }
    UUID paymentId = Ids.newUuidV7();
    repository.insertPayment(
        new Payment(
            paymentId,
            intent.id(),
            payment.paymentKey(),
            payment.totalAmountKrw(),
            "APPROVED",
            payment.method(),
            payment.approvedAt(),
            payment.easyPayProvider()));
    repository.attachReceipts(paymentId, payment.cardReceiptUrl(), payment.cashReceiptUrl());
    repository.attachCard(paymentId, payment.cardBrand(), payment.cardLast4());
    events.publishEvent(
        new PaymentConfirmed(
            intent.orderId(),
            paymentId,
            payment.totalAmountKrw(),
            payment.method(),
            intent.buyerId()));
    return PaymentOutcome.CONFIRMED;
  }

  /**
   * Approved at Toss after the intent failed or expired. There is no order left to pay, so the full
   * approved amount goes back to the buyer and staff can see it in the audit trail.
   */
  private PaymentOutcome intentAlreadyClosed(Intent intent, GatewayPayment payment) {
    String state = repository.stateOf(intent.id()).orElse("UNKNOWN");
    if ("CONFIRMED".equals(state)) {
      return PaymentOutcome.CONFIRMED;
    }
    audit.append(
        new AuditEvent(
            intent.buyerId(),
            Role.CUSTOMER,
            "payment.approved_after_close",
            TARGET_TYPE,
            intent.id().toString(),
            null,
            "{\"state\":\"" + state + "\"}",
            null));
    cancelUnhonored(intent, payment, "LATE_APPROVAL");
    return PaymentOutcome.NEEDS_REVIEW;
  }

  /**
   * Cancels a Toss approval this system will not honor. Keyed by the payment key, so a webhook
   * replay sends the same cancel. A rejection means Toss will not refund it (already canceled or
   * too late), so it is left for staff; a gateway outage throws so the webhook or confirm is
   * retried.
   */
  private void cancelUnhonored(Intent intent, GatewayPayment payment, String reason) {
    UUID key =
        UUID.nameUUIDFromBytes(
            ("unhonored:" + payment.paymentKey()).getBytes(StandardCharsets.UTF_8));
    try {
      gateway.cancel(payment.paymentKey(), reason, payment.totalAmountKrw(), key);
    } catch (PaymentRejectedException e) {
      audit.append(
          new AuditEvent(
              intent.buyerId(),
              Role.CUSTOMER,
              "payment.unhonored_cancel_rejected",
              TARGET_TYPE,
              intent.id().toString(),
              null,
              "{\"reason\":\"" + reason + "\"}",
              null));
    }
  }

  private void recordPgMismatch(Intent intent, long pgAmountKrw) {
    audit.append(
        new AuditEvent(
            intent.buyerId(),
            Role.CUSTOMER,
            "payment.pg_amount_mismatch",
            TARGET_TYPE,
            intent.id().toString(),
            null,
            null,
            "{\"expectedKrw\":" + intent.amountKrw() + ",\"pgKrw\":" + pgAmountKrw + "}"));
  }

  /**
   * Account issued, deposit pending. Replays find the intent already waiting and change nothing.
   */
  private PaymentOutcome recordWaitingForDeposit(Intent intent, GatewayPayment payment) {
    VirtualAccount va = payment.virtualAccount();
    if (va == null || va.dueAt() == null) {
      return PaymentOutcome.PENDING;
    }
    if (repository.markIntentWaitingForDeposit(intent.id(), payment.paymentKey(), va)) {
      events.publishEvent(new VirtualAccountIssued(intent.orderId(), va.dueAt()));
      return PaymentOutcome.WAITING_FOR_DEPOSIT;
    }
    return repository.stateOf(intent.id()).filter("WAITING_FOR_DEPOSIT"::equals).isPresent()
        ? PaymentOutcome.WAITING_FOR_DEPOSIT
        : PaymentOutcome.PENDING;
  }

  /** Deposit window passed with no deposit: fail the intent so the order is cancelled. */
  @Transactional
  void expireVirtualAccount(Intent intent) {
    markFailed(intent, VIRTUAL_ACCOUNT_EXPIRED);
  }

  private PaymentOutcome recordCanceled(Intent intent) {
    repository
        .findPaymentByIntent(intent.id())
        .ifPresent(p -> repository.markPaymentCanceled(p.id()));
    return PaymentOutcome.CANCELED;
  }

  private PaymentOutcome failFromPg(Intent intent, String pgStatus) {
    String code = "TOSS_" + pgStatus;
    if (repository.markIntentFailed(intent.id(), code)) {
      events.publishEvent(new PaymentFailed(intent.orderId(), code));
    }
    return PaymentOutcome.FAILED;
  }
}
