package com.kovil.settlement.internal;

import com.kovil.audit.AuditEvent;
import com.kovil.audit.AuditWriter;
import com.kovil.settlement.api.CommissionChanged;
import com.kovil.settlement.api.FeePolicyDtos.CommissionChangeRequest;
import com.kovil.settlement.api.FeePolicyDtos.FeeChangeResult;
import com.kovil.settlement.api.FeePolicyDtos.FeeVersionView;
import com.kovil.settlement.api.FeePolicyDtos.PaymentFeeChangeRequest;
import com.kovil.settlement.api.FeePolicyDtos.PaymentFeeView;
import com.kovil.settlement.api.FeePolicyDtos.PgContractRateChangeRequest;
import com.kovil.settlement.api.FeePolicyDtos.PgContractRateView;
import com.kovil.settlement.api.PaymentFeeChanged;
import com.kovil.shared.error.ProblemException;
import com.kovil.shared.security.Actor;
import com.kovil.shared.security.StepUpVerifier;
import com.kovil.system.SettingsService;
import com.kovil.system.UpdateOutcome;
import com.kovil.system.registry.SettingJson;
import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Sales commission and payment fee changes; every change is versioned and audited. */
@Service
public class FeePolicyAdminService {

  private static final String COMMISSION_CHANGED = "fee_policy.commission.changed";
  private static final String PAYMENT_CHANGED = "fee_policy.payment.changed";
  private static final String TARGET_COMMISSION = "fee_policy";
  private static final String TARGET_PAYMENT = "payment_method_fee_policy";
  static final String PG_RATE_KEY = "fees.pg.tossContractRateBp";

  private final FeePolicyAdminRepository repository;
  private final FeePolicyRepository policies;
  private final AuditWriter audit;
  private final Clock clock;
  private final StepUpVerifier stepUp;
  private final ApplicationEventPublisher events;
  private final SettingsService settings;

  FeePolicyAdminService(
      FeePolicyAdminRepository repository,
      FeePolicyRepository policies,
      AuditWriter audit,
      Clock clock,
      StepUpVerifier stepUp,
      ApplicationEventPublisher events,
      SettingsService settings) {
    this.settings = settings;
    this.stepUp = stepUp;
    this.repository = repository;
    this.policies = policies;
    this.audit = audit;
    this.clock = clock;
    this.events = events;
  }

  public List<FeeVersionView> commissionHistory() {
    return repository.commissionHistory();
  }

  public List<PaymentFeeView> paymentHistory() {
    return repository.paymentHistory();
  }

  @Transactional
  public FeeChangeResult changeCommission(
      Actor actor, CommissionChangeRequest request, String stepUpToken) {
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
    requireStepUp(actor, stepUpToken);
    int version = repository.nextCommissionVersion(categoryId);
    UUID id = UUID.randomUUID();
    repository.insertCommission(
        id,
        version,
        categoryId,
        request.rateBp(),
        current.pgPassThroughBp(),
        effectiveFrom,
        actor.userId(),
        now);
    audit.append(auditEvent(actor, COMMISSION_CHANGED, TARGET_COMMISSION, id));
    events.publishEvent(new CommissionChanged(categoryId, request.rateBp(), effectiveFrom));
    return new FeeChangeResult(id, version, effectiveFrom);
  }

  @Transactional
  public FeeChangeResult changePaymentFee(
      Actor actor, PaymentFeeChangeRequest request, String stepUpToken) {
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
    requireStepUp(actor, stepUpToken);
    int version = repository.nextPaymentVersion(method);
    UUID id = UUID.randomUUID();
    repository.insertPayment(
        id, version, method, request.rateBp(), effectiveFrom, actor.userId(), now);
    audit.append(auditEvent(actor, PAYMENT_CHANGED, TARGET_PAYMENT, id));
    events.publishEvent(new PaymentFeeChanged(method, request.rateBp(), effectiveFrom));
    return new FeeChangeResult(id, version, effectiveFrom);
  }

  /** PG contract rate lives in the settings registry (audited there); null request clears it. */
  public PgContractRateView pgContractRate() {
    return new PgContractRateView(parseRate(settings.resolveText(PG_RATE_KEY)));
  }

  @Transactional
  public PgContractRateView changePgContractRate(
      Actor actor, PgContractRateChangeRequest request, String stepUpToken) {
    requireStepUp(actor, stepUpToken);
    Integer rateBp = request.rateBp();
    String stored = rateBp == null ? "" : rateBp.toString();
    UpdateOutcome outcome = settings.update(actor, PG_RATE_KEY, SettingJson.of(stored), null);
    if (outcome instanceof UpdateOutcome.Requested) {
      throw new IllegalStateException("PG rate write unexpectedly queued as change request");
    }
    return new PgContractRateView(rateBp);
  }

  private static Integer parseRate(String stored) {
    return stored.isEmpty() ? null : Integer.valueOf(stored);
  }

  private void requireStepUp(Actor actor, String stepUpToken) {
    if (!stepUp.consume(actor, stepUpToken)) {
      throw new ProblemException(
          HttpStatus.PRECONDITION_FAILED,
          ProblemException.STEP_UP_REQUIRED,
          "step-up required to change fee rates");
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
