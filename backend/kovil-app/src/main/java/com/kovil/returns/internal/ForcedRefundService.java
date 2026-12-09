package com.kovil.returns.internal;

import com.kovil.audit.AuditEvent;
import com.kovil.audit.AuditWriter;
import com.kovil.payment.api.PaymentApi;
import com.kovil.returns.api.ForcedRefundDtos.DecisionRequest;
import com.kovil.returns.api.ForcedRefundDtos.ForcedRefundRequest;
import com.kovil.returns.api.ForcedRefundDtos.ForcedRefundView;
import com.kovil.shared.error.ProblemException;
import com.kovil.shared.id.Ids;
import com.kovil.shared.security.Actor;
import com.kovil.shared.security.StepUpVerifier;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Discretionary refund on a help-request claim. CS requests; a different finance user approves, and
 * only the approval moves money. Requester and approver must differ.
 */
@Service
public class ForcedRefundService {

  static final String REQUESTED = "returns.forced_refund_requested";
  static final String APPROVED = "returns.forced_refund_approved";
  static final String REJECTED = "returns.forced_refund_rejected";
  static final String TARGET = "forced_refund_request";
  static final String PENDING = "PENDING";
  private static final Set<String> STATES = Set.of(PENDING, "APPROVED", "REJECTED");
  private static final int LIST_LIMIT = 100;

  private final ForcedRefundRepository repo;
  private final ReturnRepository returns;
  private final PaymentApi payments;
  private final AuditWriter audit;
  private final StepUpVerifier stepUp;

  ForcedRefundService(
      ForcedRefundRepository repo,
      ReturnRepository returns,
      PaymentApi payments,
      AuditWriter audit,
      StepUpVerifier stepUp) {
    this.repo = repo;
    this.returns = returns;
    this.payments = payments;
    this.audit = audit;
    this.stepUp = stepUp;
  }

  @Transactional
  public ForcedRefundView request(Actor actor, UUID returnId, ForcedRefundRequest body) {
    String reason = requireReason(body.reason());
    ReturnRow ret = returns.findById(returnId).orElseThrow(ReturnErrors::notFound);
    if (repo.hasPending(returnId)) {
      throw ReturnErrors.conflict(
          "FORCED_REFUND_PENDING", "a forced refund is already awaiting approval");
    }
    UUID id = Ids.newUuidV7();
    repo.insert(id, returnId, ret.orderId(), body.amountKrw(), reason, actor.userId());
    auditChange(actor, REQUESTED, id, null, PENDING, reason);
    return repo.find(id).orElseThrow();
  }

  @Transactional(readOnly = true)
  public List<ForcedRefundView> list(String status) {
    String value = status == null ? "" : status.strip().toUpperCase(Locale.ROOT);
    if (!STATES.contains(value)) {
      throw ReturnErrors.invalid("unknown status");
    }
    return repo.list(value, LIST_LIMIT);
  }

  /** Refused without a fresh step-up token; the refund runs in the same transaction. */
  @Transactional
  public void approve(Actor actor, UUID id, String stepUpToken) {
    if (!stepUp.consume(actor, stepUpToken)) {
      throw new ProblemException(
          HttpStatus.PRECONDITION_FAILED, ProblemException.STEP_UP_REQUIRED, "step-up required");
    }
    ForcedRefundView request = pendingFor(actor, id);
    if (!repo.decide(id, "APPROVED", actor.userId(), null)) {
      throw ProblemException.conflict("forced_refund.decided", "forced refund already decided");
    }
    payments.refundPartial(request.orderId(), request.amountKrw(), 0, request.reason(), id, null);
    auditChange(actor, APPROVED, id, PENDING, "APPROVED", request.reason());
  }

  @Transactional
  public ForcedRefundView reject(Actor actor, UUID id, DecisionRequest body) {
    String reason = requireReason(body.reason());
    pendingFor(actor, id);
    if (!repo.decide(id, "REJECTED", actor.userId(), reason)) {
      throw ProblemException.conflict("forced_refund.decided", "forced refund already decided");
    }
    auditChange(actor, REJECTED, id, PENDING, "REJECTED", reason);
    return repo.find(id).orElseThrow();
  }

  /** The requester may not approve their own request. */
  private ForcedRefundView pendingFor(Actor actor, UUID id) {
    ForcedRefundView request =
        repo.find(id).orElseThrow(() -> ProblemException.notFound("forced refund not found"));
    if (!PENDING.equals(request.status())) {
      throw ProblemException.conflict("forced_refund.decided", "forced refund already decided");
    }
    if (request.requestedBy() == actor.userId()) {
      throw ProblemException.forbidden("the requester cannot decide their own forced refund");
    }
    return request;
  }

  private static String requireReason(String reason) {
    String value = reason == null ? "" : reason.strip();
    if (value.isEmpty()) {
      throw ReturnErrors.invalid("reason is required");
    }
    return value;
  }

  private void auditChange(
      Actor actor, String action, UUID id, String before, String after, String reason) {
    audit.append(
        new AuditEvent(
            actor.userId(),
            actor.highestRole().orElse(null),
            action,
            TARGET,
            id.toString(),
            before,
            after,
            reason));
  }
}
