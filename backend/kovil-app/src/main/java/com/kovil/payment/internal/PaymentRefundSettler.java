package com.kovil.payment.internal;

import com.kovil.audit.AuditEvent;
import com.kovil.audit.AuditWriter;
import com.kovil.payment.api.GatewayPayment;
import com.kovil.payment.api.PaymentEvents.RefundCompleted;
import com.kovil.payment.api.PaymentGateway;
import com.kovil.payment.api.PaymentGatewayUnavailableException;
import com.kovil.payment.api.PaymentRejectedException;
import com.kovil.payment.api.RefundAccountCodec;
import com.kovil.payment.internal.PaymentRepository.PendingRefund;
import com.kovil.shared.crypto.FieldCipher;
import com.kovil.shared.scheduling.HeartbeatJob;
import com.kovil.shared.security.Role;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * Sends reserved refunds to the PG outside any database transaction. The PG call is keyed by the
 * refund id, so a retry never refunds twice. Definite rejections release the reservation; outages
 * leave the row PENDING for the reconciler.
 */
@Component
class PaymentRefundSettler {

  private static final Logger LOG = LoggerFactory.getLogger(PaymentRefundSettler.class);
  private static final String TARGET_TYPE = "payment_refund";

  /** Rows younger than this are left to the AFTER_COMMIT attempt that is still in flight. */
  static final Duration STALE_AFTER = Duration.ofMinutes(1);

  static final Duration LEASE = Duration.ofMinutes(5);
  static final int BATCH_SIZE = 50;

  private final PaymentRepository repository;
  private final PaymentGateway gateway;
  private final TransactionTemplate tx;
  private final AuditWriter audit;
  private final FieldCipher cipher;
  private final Clock clock;
  private final ApplicationEventPublisher events;

  PaymentRefundSettler(
      PaymentRepository repository,
      PaymentGateway gateway,
      TransactionTemplate tx,
      AuditWriter audit,
      FieldCipher cipher,
      Clock clock,
      ApplicationEventPublisher events) {
    this.repository = repository;
    this.gateway = gateway;
    this.tx = tx;
    this.audit = audit;
    this.cipher = cipher;
    this.clock = clock;
    this.events = events;
  }

  @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
  void onRefundReserved(RefundReserved event) {
    settle(event.refundId());
  }

  @HeartbeatJob("payment-refund-reconcile")
  @Scheduled(fixedDelayString = "${kovil.payment.refund-reconcile-ms:60000}")
  void reconcile() {
    Instant now = clock.instant();
    repository
        .claimStaleRefunds(now, now.minus(STALE_AFTER), now.plus(LEASE), BATCH_SIZE)
        .forEach(this::settleIsolated);
  }

  void settle(UUID refundId) {
    Optional<PendingRefund> found = repository.findRefund(refundId);
    if (found.isEmpty() || !"PENDING".equals(found.get().status())) {
      return;
    }
    PendingRefund refund = found.get();
    GatewayPayment cancelled;
    try {
      cancelled =
          gateway.cancel(
              refund.tossPaymentKey(),
              refund.reason(),
              refund.amountKrw(),
              refund.id(),
              RefundAccountCodec.open(cipher, refund.accountEnc()));
    } catch (PaymentRejectedException e) {
      tx.executeWithoutResult(s -> giveUp(refund, e.getMessage()));
      return;
    } catch (PaymentGatewayUnavailableException e) {
      LOG.warn("refund {} left pending: provider unavailable", refund.id());
      return;
    }
    String approvalNo = cancelled == null ? null : cancelled.cancelTransactionKey();
    tx.executeWithoutResult(s -> finish(refund, approvalNo));
  }

  private void finish(PendingRefund refund, String approvalNo) {
    repository.markRefundDone(refund.id(), approvalNo);
    repository.markFullyCanceled(refund.paymentId());
    events.publishEvent(
        new RefundCompleted(refund.id(), refund.paymentId(), refund.buyerId(), refund.amountKrw()));
  }

  private void giveUp(PendingRefund refund, String error) {
    if (repository.failRefund(refund.id(), refund.paymentId(), refund.amountKrw())) {
      audit.append(
          new AuditEvent(
              refund.buyerId(),
              Role.CUSTOMER,
              "payment.refund_rejected",
              TARGET_TYPE,
              refund.id().toString(),
              null,
              "{\"reason\":\"" + error + "\"}",
              null));
    }
  }

  private void settleIsolated(UUID refundId) {
    try {
      settle(refundId);
    } catch (RuntimeException ex) {
      LOG.error("refund reconcile failed for {}", refundId, ex);
    }
  }
}
