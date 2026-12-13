package com.kovil.returns.internal;

import com.kovil.payment.api.RefundAccountCodec;
import com.kovil.returns.api.ReturnDtos.DiscretionaryRefundView;
import com.kovil.returns.api.ReturnRefundRequested;
import com.kovil.returns.api.ReturnStatus;
import com.kovil.shared.crypto.FieldCipher;
import com.kovil.shared.error.ProblemException;
import com.kovil.shared.id.Ids;
import com.kovil.shared.security.Actor;
import com.kovil.shared.security.StepUpVerifier;
import java.time.Clock;
import java.util.List;
import java.util.UUID;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Discretionary (직권) refund for a help-requested, rejected claim. CS requests; a different finance
 * user approves. Approval publishes the same refund event a completed return does, so the payment
 * and settlement steps are the shared ones. A failed refund rolls the approval back. Approval moves
 * money, so it needs a fresh step-up token like every other admin refund.
 */
@Service
public class DiscretionaryRefundService {

  static final String PENDING = "PENDING";
  static final String APPROVED = "APPROVED";
  static final String REJECTED = "REJECTED";
  private static final int DEFAULT_LIMIT = 50;
  private static final int MAX_LIMIT = 100;

  private final DiscretionaryRefundRepository repo;
  private final ReturnRepository returns;
  private final ApplicationEventPublisher events;
  private final FieldCipher cipher;
  private final StepUpVerifier stepUp;
  private final Clock clock;

  DiscretionaryRefundService(
      DiscretionaryRefundRepository repo,
      ReturnRepository returns,
      ApplicationEventPublisher events,
      FieldCipher cipher,
      StepUpVerifier stepUp,
      Clock clock) {
    this.repo = repo;
    this.returns = returns;
    this.events = events;
    this.cipher = cipher;
    this.stepUp = stepUp;
    this.clock = clock;
  }

  /** The amount cap is enforced by the payment module when the refund is executed on approval. */
  @Transactional
  public DiscretionaryRefundView request(
      long staffId, UUID returnId, long amountKrw, String reason) {
    ReturnRow row = returns.findById(returnId).orElseThrow(ReturnErrors::notFound);
    if (row.status() != ReturnStatus.REJECTED || row.helpRequestedAt() == null) {
      throw ReturnErrors.conflict(
          ReturnErrors.ILLEGAL_TRANSITION,
          "Discretionary refund needs a help-requested, rejected return");
    }
    if (repo.hasOpenRequest(returnId)) {
      throw ReturnErrors.conflict(
          ReturnErrors.ALREADY_OPEN, "A refund request is already awaiting approval");
    }
    UUID id = Ids.newUuidV7();
    repo.insert(id, returnId, row.orderId(), amountKrw, reason, staffId, clock.instant());
    return repo.findForUpdate(id).orElseThrow(ReturnErrors::notFound);
  }

  @Transactional
  public DiscretionaryRefundView approve(Actor approver, UUID id, String note, String stepUpToken) {
    if (!stepUp.consume(approver, stepUpToken)) {
      throw new ProblemException(
          HttpStatus.PRECONDITION_FAILED, ProblemException.STEP_UP_REQUIRED, "step-up required");
    }
    long approverId = approver.userId();
    DiscretionaryRefundView request = pendingLocked(id, approverId);
    ReturnRow row = returns.findById(request.returnId()).orElseThrow(ReturnErrors::notFound);
    repo.decide(id, APPROVED, approverId, note, clock.instant());
    events.publishEvent(
        new ReturnRefundRequested(
            row.id(),
            row.orderId(),
            row.sellerOrderId(),
            row.buyerId(),
            request.amountKrw(),
            request.amountKrw(),
            0L,
            0L,
            row.reason(),
            clock.instant(),
            RefundAccountCodec.open(cipher, row.refundAccountEnc())));
    return repo.findForUpdate(id).orElseThrow(ReturnErrors::notFound);
  }

  @Transactional
  public DiscretionaryRefundView reject(long approverId, UUID id, String note) {
    pendingLocked(id, approverId);
    repo.decide(id, REJECTED, approverId, note, clock.instant());
    return repo.findForUpdate(id).orElseThrow(ReturnErrors::notFound);
  }

  @Transactional(readOnly = true)
  public List<DiscretionaryRefundView> list(String status, Integer limit) {
    int size = limit == null ? DEFAULT_LIMIT : Math.clamp(limit, 1, MAX_LIMIT);
    return repo.list(status, size);
  }

  /** Locks a PENDING request and refuses a decision by the person who asked for it. */
  private DiscretionaryRefundView pendingLocked(UUID id, long approverId) {
    DiscretionaryRefundView request = repo.findForUpdate(id).orElseThrow(ReturnErrors::notFound);
    if (!PENDING.equals(request.status())) {
      throw ReturnErrors.conflict(ReturnErrors.ILLEGAL_TRANSITION, request.status() + " is final");
    }
    if (request.requestedBy() == approverId) {
      throw ReturnErrors.conflict(
          ReturnErrors.ILLEGAL_TRANSITION, "The requester cannot decide their own refund");
    }
    return request;
  }
}
