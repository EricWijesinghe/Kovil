package com.kovil.payment.internal;

import com.kovil.audit.AuditEvent;
import com.kovil.audit.AuditWriter;
import com.kovil.payment.api.AdminRefundDtos.PaymentRefunds;
import com.kovil.payment.api.AdminRefundDtos.PgCancelCheck;
import com.kovil.payment.api.AdminRefundDtos.RefundLine;
import com.kovil.payment.api.GatewayPayment;
import com.kovil.payment.api.PaymentGateway;
import com.kovil.payment.api.RefundCertificateRequested;
import com.kovil.payment.internal.PaymentRefundAdminRepository.PaymentRow;
import com.kovil.payment.internal.PaymentRefundAdminRepository.RefundRow;
import com.kovil.shared.error.ProblemException;
import com.kovil.shared.security.Actor;
import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;

/**
 * Finance refund lookup and cancellation certificate resend. Reads only; no money moves. The resend
 * is published as an event; the notify module sends it.
 */
@Service
public class PaymentRefundAdminService {

  static final String CERTIFICATE_RESEND_REQUESTED = "payment.certificate_resend_requested";
  static final int HELP_CHECK_BUSINESS_DAYS = 10;
  private static final String NO_APPROVAL_NO = "-";

  private final PaymentRefundAdminRepository repository;
  private final ApplicationEventPublisher events;
  private final AuditWriter audit;
  private final PaymentGateway gateway;
  private final Clock clock;

  PaymentRefundAdminService(
      PaymentRefundAdminRepository repository,
      ApplicationEventPublisher events,
      AuditWriter audit,
      PaymentGateway gateway,
      Clock clock) {
    this.repository = repository;
    this.events = events;
    this.audit = audit;
    this.gateway = gateway;
    this.clock = clock;
  }

  public List<PaymentRefunds> lookup(UUID orderId, boolean overseasOnly) {
    return repository.paymentsOfOrder(orderId, overseasOnly).stream().map(this::view).toList();
  }

  /** Requests a resend of the cancellation certificate. Refused when the payment has no refund. */
  public void resendCertificate(Actor actor, UUID paymentId) {
    PaymentRow payment =
        repository
            .findPayment(paymentId)
            .orElseThrow(() -> ProblemException.notFound("payment not found"));
    List<RefundRow> refunds = repository.refundsOf(paymentId);
    if (refunds.isEmpty()) {
      throw ProblemException.conflict("refund.none", "payment has no refund to certify");
    }
    events.publishEvent(
        new RefundCertificateRequested(
            payment.buyerId(),
            payment.orderId(),
            payment.refundedKrw(),
            approvalNo(refunds.get(refunds.size() - 1))));
    audit.append(
        new AuditEvent(
            actor.userId(),
            actor.highestRole().orElse(null),
            CERTIFICATE_RESEND_REQUESTED,
            "payment",
            paymentId.toString(),
            null,
            null,
            null));
  }

  /**
   * Overseas card help request after 10 business days from the last refund: asks the PG whether the
   * cancel is on its records. Read only; no money moves. Other payments return eligible=false and
   * never reach the PG.
   */
  public PgCancelCheck pgCancelCheck(UUID paymentId) {
    PaymentRow payment =
        repository
            .findPayment(paymentId)
            .orElseThrow(() -> ProblemException.notFound("payment not found"));
    List<RefundRow> refunds = repository.refundsOf(paymentId);
    if (refunds.isEmpty()) {
      throw ProblemException.conflict("refund.none", "payment has no refund to check");
    }
    Instant now = clock.instant();
    int days = BusinessDays.between(refunds.get(refunds.size() - 1).createdAt(), now);
    boolean eligible = payment.overseasCard() && days >= HELP_CHECK_BUSINESS_DAYS;
    if (!eligible) {
      return new PgCancelCheck(paymentId, days, false, null, payment.refundedKrw());
    }
    String paymentKey =
        repository
            .paymentKeyOf(paymentId)
            .orElseThrow(() -> ProblemException.notFound("payment not found"));
    GatewayPayment pg = gateway.fetchByPaymentKey(paymentKey);
    return new PgCancelCheck(paymentId, days, true, pg.status(), payment.refundedKrw());
  }

  private PaymentRefunds view(PaymentRow payment) {
    List<RefundLine> lines =
        repository.refundsOf(payment.id()).stream()
            .map(r -> new RefundLine(r.id(), r.amountKrw(), r.createdAt(), r.cancelApprovalNo()))
            .toList();
    return new PaymentRefunds(
        payment.id(),
        payment.orderId(),
        payment.status(),
        payment.overseasCard(),
        payment.amountKrw(),
        payment.refundedKrw(),
        payment.canceledAt(),
        lines);
  }

  private static String approvalNo(RefundRow refund) {
    return refund.cancelApprovalNo() == null ? NO_APPROVAL_NO : refund.cancelApprovalNo();
  }
}
