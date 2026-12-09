package com.kovil.settlement.internal;

import com.kovil.audit.AuditEvent;
import com.kovil.audit.AuditWriter;
import com.kovil.settlement.api.FeeChangeScheduled;
import com.kovil.settlement.api.FeePolicyDtos.CommissionChangeRequest;
import com.kovil.settlement.api.FeePolicyDtos.FeeChangeResult;
import com.kovil.settlement.api.FeePolicyDtos.FeeVersionView;
import com.kovil.settlement.api.FeePolicyDtos.PaymentFeeChangeRequest;
import com.kovil.settlement.api.FeePolicyDtos.PaymentFeeView;
import com.kovil.shared.error.ProblemException;
import com.kovil.shared.security.Actor;
import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Sales commission and payment fee changes; every change is versioned and audited. */
@Service
public class FeePolicyAdminService {

  private static final String COMMISSION_CHANGED = "fee_policy.commission.changed";
  private static final String PAYMENT_CHANGED = "fee_policy.payment.changed";
  private static final String TARGET_COMMISSION = "fee_policy";
  private static final String TARGET_PAYMENT = "payment_method_fee_policy";

  private final FeePolicyAdminRepository repository;
  private final FeePolicyRepository policies;
  private final AuditWriter audit;
  private final Clock clock;
  private final SellerDirectory sellers;
  private final ApplicationEventPublisher events;

  FeePolicyAdminService(
      FeePolicyAdminRepository repository,
      FeePolicyRepository policies,
      AuditWriter audit,
      Clock clock,
      SellerDirectory sellers,
      ApplicationEventPublisher events) {
    this.repository = repository;
    this.policies = policies;
    this.audit = audit;
    this.clock = clock;
    this.sellers = sellers;
    this.events = events;
  }

  public List<FeeVersionView> commissionHistory() {
    return repository.commissionHistory();
  }

  public List<PaymentFeeView> paymentHistory() {
    return repository.paymentHistory();
  }

  @Transactional
  public FeeChangeResult changeCommission(Actor actor, CommissionChangeRequest request) {
    Instant now = clock.instant();
    repository.lockFeeDomain();
    Long categoryId = request.categoryId();
    if (categoryId != null && !repository.categoryExists(categoryId)) {
      throw ProblemException.notFound("category not found");
    }
    if (repository.commissionPending(categoryId)) {
      throw ProblemException.conflict(
          FeeChangeRules.RATE_CHANGE_PENDING, "a rate change is already scheduled");
    }
    FeePolicy current = policies.current(categoryId, now);
    Instant effectiveFrom =
        FeeChangeRules.effectiveFor(
            current.rateBp(), request.rateBp(), request.effectiveFrom(), now);
    int version = repository.nextCommissionVersion(categoryId);
    UUID id = UUID.randomUUID();
    repository.insertCommission(
        id, version, categoryId, request.rateBp(), current.pgPassThroughBp(), effectiveFrom);
    audit.append(auditEvent(actor, COMMISSION_CHANGED, TARGET_COMMISSION, id));
    announceIncrease("SALES", request.rateBp(), effectiveFrom, now);
    return new FeeChangeResult(id, version, effectiveFrom);
  }

  @Transactional
  public FeeChangeResult changePaymentFee(Actor actor, PaymentFeeChangeRequest request) {
    Instant now = clock.instant();
    repository.lockFeeDomain();
    String method = request.method();
    if (repository.paymentPending(method)) {
      throw ProblemException.conflict(
          FeeChangeRules.RATE_CHANGE_PENDING, "a rate change is already scheduled");
    }
    int currentBp =
        repository
            .currentPaymentBp(method, now)
            .orElseThrow(() -> new IllegalStateException("no payment fee for " + method));
    Instant effectiveFrom =
        FeeChangeRules.effectiveFor(currentBp, request.rateBp(), request.effectiveFrom(), now);
    int version = repository.nextPaymentVersion(method);
    UUID id = UUID.randomUUID();
    repository.insertPayment(id, version, method, request.rateBp(), effectiveFrom);
    audit.append(auditEvent(actor, PAYMENT_CHANGED, TARGET_PAYMENT, id));
    announceIncrease("PAYMENT", request.rateBp(), effectiveFrom, now);
    return new FeeChangeResult(id, version, effectiveFrom);
  }

  /** Only a scheduled (future) rate is an increase that needs the notice; a cut applies at now. */
  private void announceIncrease(String kind, int rateBp, Instant effectiveFrom, Instant now) {
    if (effectiveFrom.isAfter(now)) {
      events.publishEvent(
          new FeeChangeScheduled(kind, rateBp, effectiveFrom, sellers.approvedSellerIds()));
    }
  }

  private static AuditEvent auditEvent(Actor actor, String action, String targetType, UUID id) {
    return new AuditEvent(
        actor.userId(),
        actor.highestRole().orElse(null),
        action,
        targetType,
        id.toString(),
        null,
        null,
        null);
  }
}
