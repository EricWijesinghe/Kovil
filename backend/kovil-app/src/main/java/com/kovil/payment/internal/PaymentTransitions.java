package com.kovil.payment.internal;

import com.kovil.audit.AuditEvent;
import com.kovil.audit.AuditWriter;
import com.kovil.payment.api.GatewayPayment;
import com.kovil.payment.api.PaymentEvents.PaymentConfirmed;
import com.kovil.payment.api.PaymentEvents.PaymentFailed;
import com.kovil.payment.api.PaymentEvents.VirtualAccountIssued;
import com.kovil.payment.api.VirtualAccount;
import com.kovil.payment.internal.PaymentRepository.Intent;
import com.kovil.payment.internal.PaymentRepository.Payment;
import com.kovil.shared.id.Ids;
import com.kovil.shared.security.Role;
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

  PaymentTransitions(
      PaymentRepository repository, AuditWriter audit, ApplicationEventPublisher events) {
    this.repository = repository;
    this.audit = audit;
    this.events = events;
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
      return PaymentOutcome.AMOUNT_MISMATCH;
    }
    if (!repository.markIntentConfirmed(intent.id(), payment.paymentKey())) {
      return intentAlreadyClosed(intent);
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
    events.publishEvent(
        new PaymentConfirmed(
            intent.orderId(),
            paymentId,
            payment.totalAmountKrw(),
            payment.method(),
            intent.buyerId()));
    return PaymentOutcome.CONFIRMED;
  }

  /** Approved at Toss after the intent failed or expired: money moved, so flag for staff. */
  private PaymentOutcome intentAlreadyClosed(Intent intent) {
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
    return PaymentOutcome.NEEDS_REVIEW;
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
