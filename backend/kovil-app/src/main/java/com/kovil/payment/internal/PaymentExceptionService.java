package com.kovil.payment.internal;

import com.kovil.audit.AuditEvent;
import com.kovil.audit.AuditWriter;
import com.kovil.payment.api.AdminPaymentDtos.ExceptionRefundBody;
import com.kovil.payment.api.AdminPaymentDtos.PaymentExceptionRow;
import com.kovil.payment.api.AdminPaymentDtos.VirtualAccountRow;
import com.kovil.payment.api.PaymentApi;
import com.kovil.payment.internal.PaymentExceptionRepository.ExceptionRef;
import com.kovil.shared.error.ProblemException;
import com.kovil.shared.security.Actor;
import com.kovil.shared.security.StepUpVerifier;
import com.kovil.shared.web.ApiException;
import com.kovil.shared.web.ErrorCode;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Finance view of virtual-account deposits and the payment exception queue. A refund of an
 * exception goes through the ledger-backed partial refund, is step-up protected and is audited.
 */
@Service
public class PaymentExceptionService {

  static final String EXCEPTION_REFUNDED = "payment.exception_refunded";
  static final String EXCEPTION_TARGET = "payment_exception";
  private static final Set<String> VA_STATES =
      Set.of("WAITING_FOR_DEPOSIT", "CONFIRMED", "EXPIRED", "FAILED");
  private static final Set<String> EXCEPTION_STATES = Set.of("OPEN", "REFUNDED");

  private final PaymentExceptionRepository repository;
  private final PaymentApi payments;
  private final AuditWriter audit;
  private final StepUpVerifier stepUp;

  PaymentExceptionService(
      PaymentExceptionRepository repository,
      PaymentApi payments,
      AuditWriter audit,
      StepUpVerifier stepUp) {
    this.repository = repository;
    this.payments = payments;
    this.audit = audit;
    this.stepUp = stepUp;
  }

  public List<VirtualAccountRow> virtualAccounts(String status) {
    return repository.virtualAccounts(checked(status, VA_STATES));
  }

  public List<PaymentExceptionRow> exceptions(String status) {
    return repository.exceptions(checked(status, EXCEPTION_STATES));
  }

  /** Refunds an OPEN exception in full. Refused without a fresh step-up token and a reason. */
  @Transactional
  public void refund(Actor actor, UUID exceptionId, ExceptionRefundBody body, String stepUpToken) {
    String reason = body == null || body.reason() == null ? "" : body.reason().strip();
    if (reason.isEmpty()) {
      throw new ApiException(
          HttpStatus.UNPROCESSABLE_CONTENT, ErrorCode.VALIDATION_FAILED, "reason is required");
    }
    if (!stepUp.consume(actor, stepUpToken)) {
      throw new ProblemException(
          HttpStatus.PRECONDITION_FAILED, ProblemException.STEP_UP_REQUIRED, "step-up required");
    }
    ExceptionRef exception =
        repository
            .findException(exceptionId)
            .orElseThrow(() -> ProblemException.notFound("payment exception not found"));
    if (!repository.markRefunded(exception.id(), actor.userId(), reason)) {
      throw ProblemException.conflict("payment_exception.resolved", "exception already resolved");
    }
    payments.refundPartial(
        exception.orderId(),
        exception.amountKrw(),
        0,
        reason,
        exception.id(),
        body.refundAccount());
    audit.append(
        new AuditEvent(
            actor.userId(),
            actor.highestRole().orElse(null),
            EXCEPTION_REFUNDED,
            EXCEPTION_TARGET,
            exception.id().toString(),
            exception.status(),
            "REFUNDED",
            reason));
  }

  private static String checked(String status, Set<String> allowed) {
    String value = status == null ? "" : status.strip().toUpperCase(Locale.ROOT);
    if (!allowed.contains(value)) {
      throw new ApiException(
          HttpStatus.UNPROCESSABLE_CONTENT, ErrorCode.VALIDATION_FAILED, "unknown status");
    }
    return value;
  }
}
