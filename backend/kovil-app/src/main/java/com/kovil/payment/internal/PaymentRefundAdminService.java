package com.kovil.payment.internal;

import com.kovil.audit.AuditEvent;
import com.kovil.audit.AuditWriter;
import com.kovil.notify.api.NotifyApi;
import com.kovil.notify.api.NotifyCategory;
import com.kovil.notify.api.TemplateKey;
import com.kovil.payment.api.AdminRefundDtos.PaymentRefunds;
import com.kovil.payment.api.AdminRefundDtos.RefundLine;
import com.kovil.payment.internal.PaymentRefundAdminRepository.PaymentRow;
import com.kovil.payment.internal.PaymentRefundAdminRepository.RefundRow;
import com.kovil.shared.error.ProblemException;
import com.kovil.shared.security.Actor;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.stereotype.Service;

/** Finance refund lookup and cancellation certificate resend. Reads only; no money moves. */
@Service
public class PaymentRefundAdminService {

  static final String CERTIFICATE_RESENT = "payment.certificate_resent";
  private static final String NO_APPROVAL_NO = "-";

  private final PaymentRefundAdminRepository repository;
  private final NotifyApi notify;
  private final AuditWriter audit;

  PaymentRefundAdminService(
      PaymentRefundAdminRepository repository, NotifyApi notify, AuditWriter audit) {
    this.repository = repository;
    this.notify = notify;
    this.audit = audit;
  }

  public List<PaymentRefunds> lookup(UUID orderId, boolean overseasOnly) {
    return repository.paymentsOfOrder(orderId, overseasOnly).stream()
        .map(this::view)
        .toList();
  }

  /**
   * Resends the cancellation certificate to the buyer through the notify port. Returns false when
   * notify suppressed the message. Refused when the payment has no refund yet.
   */
  public boolean resendCertificate(Actor actor, UUID paymentId) {
    PaymentRow payment =
        repository
            .findPayment(paymentId)
            .orElseThrow(() -> ProblemException.notFound("payment not found"));
    List<RefundRow> refunds = repository.refundsOf(paymentId);
    if (refunds.isEmpty()) {
      throw ProblemException.conflict("refund.none", "payment has no refund to certify");
    }
    String approvalNo = approvalNo(refunds.get(refunds.size() - 1));
    boolean sent =
        notify.enqueue(
            payment.buyerId(),
            NotifyCategory.SERVICE,
            TemplateKey.REFUND_CERTIFICATE,
            Map.of(
                "orderNo", payment.orderId().toString(),
                "approvalNo", approvalNo,
                "amount", String.valueOf(payment.refundedKrw())));
    audit.append(
        new AuditEvent(
            actor.userId(),
            actor.highestRole().orElse(null),
            CERTIFICATE_RESENT,
            "payment",
            paymentId.toString(),
            null,
            null,
            "{\"sent\":" + sent + "}"));
    return sent;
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
