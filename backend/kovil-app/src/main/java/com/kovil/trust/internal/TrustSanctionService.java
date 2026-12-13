package com.kovil.trust.internal;

import com.kovil.shared.id.Ids;
import com.kovil.shared.security.Actor;
import com.kovil.trust.api.TrustDtos.AppealDecision;
import com.kovil.trust.api.TrustDtos.AppealView;
import com.kovil.trust.api.TrustDtos.SanctionRequest;
import com.kovil.trust.api.TrustDtos.SanctionView;
import com.kovil.trust.api.TrustDtos.SubjectType;
import com.kovil.trust.api.TrustEnforcementChanged;
import com.kovil.trust.internal.TrustSanctionRepository.AppealRow;
import com.kovil.trust.internal.TrustSanctionRepository.SanctionRow;
import java.time.Clock;
import java.time.Instant;
import java.util.UUID;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Issues and lifts sanctions, and decides appeals. Each change is audited and published. */
@Service
public class TrustSanctionService {

  static final String ACTIVE = "ACTIVE";
  static final String LIFTED = "LIFTED";
  static final String PENDING = "PENDING";

  private final TrustSanctionRepository sanctions;
  private final TrustSubjects subjects;
  private final TrustAudit audit;
  private final ApplicationEventPublisher events;
  private final Clock clock;

  TrustSanctionService(
      TrustSanctionRepository sanctions,
      TrustSubjects subjects,
      TrustAudit audit,
      ApplicationEventPublisher events,
      Clock clock) {
    this.sanctions = sanctions;
    this.subjects = subjects;
    this.audit = audit;
    this.events = events;
    this.clock = clock;
  }

  /** Staff-issued sanction against a product or an account, addressed by public id. */
  @Transactional
  public SanctionView issueDirect(Actor actor, SanctionRequest request) {
    return issue(actor, resolveTarget(request));
  }

  /** Issues a sanction for a report or takedown. Caller has already validated the subject. */
  @Transactional
  public SanctionView issue(Actor actor, NewSanction requested) {
    Instant now = clock.instant();
    NewSanction sanction = withFixedExpiry(requested, now);
    TrustPolicy.requireKindFits(sanction.subjectType(), sanction.kind());
    TrustPolicy.requireFutureExpiry(sanction.expiresAt(), now);
    UUID id = Ids.newUuidV7();
    sanctions.insert(id, sanction, actor.userId(), now);
    audit.record(actor, "TRUST_SANCTION_ISSUED", "trust_sanction", id, ACTIVE);
    SanctionRow row = sanctions.lock(id).orElseThrow();
    publish(row, true, now);
    return TrustViews.sanction(row, ACTIVE);
  }

  @Transactional
  public SanctionView lift(Actor actor, UUID id) {
    SanctionRow row = sanctions.lock(id).orElseThrow(TrustErrors::notFound);
    if (!ACTIVE.equals(row.status())) {
      throw TrustErrors.conflict("Sanction is not active");
    }
    liftRow(actor, row, clock.instant());
    return TrustViews.sanction(row, LIFTED);
  }

  /** Lifts every active sanction tied to a takedown (restore path). */
  @Transactional
  public void liftForTakedown(Actor actor, UUID takedownId) {
    Instant now = clock.instant();
    for (SanctionRow row : sanctions.activeByTakedown(takedownId)) {
      liftRow(actor, row, now);
    }
  }

  /** The subject may appeal one in-force sanction once. Foreign ids are NOT_FOUND. */
  @Transactional
  public AppealView appeal(Actor actor, UUID sanctionId, String body) {
    SanctionRow row = sanctions.lock(sanctionId).orElseThrow(TrustErrors::notFound);
    Instant now = clock.instant();
    if (row.subjectUserId() != actor.userId()) {
      throw TrustErrors.notFound();
    }
    if (!ACTIVE.equals(row.status()) || !TrustPolicy.stillInForce(row.expiresAt(), now)) {
      throw TrustErrors.conflict("Sanction is not in force");
    }
    if (sanctions.appealExists(sanctionId)) {
      throw TrustErrors.conflict("Sanction already appealed");
    }
    UUID appealId = Ids.newUuidV7();
    sanctions.insertAppeal(appealId, sanctionId, actor.userId(), body, now);
    audit.record(actor, "TRUST_APPEAL_FILED", "trust_appeal", appealId, PENDING);
    return new AppealView(appealId, sanctionId, PENDING, now);
  }

  /** OVERTURNED lifts the sanction. UPHELD leaves it in force. */
  @Transactional
  public AppealView decideAppeal(Actor actor, UUID appealId, AppealDecision decision) {
    AppealRow appeal = sanctions.lockAppeal(appealId).orElseThrow(TrustErrors::notFound);
    if (!PENDING.equals(appeal.status())) {
      throw TrustErrors.conflict("Appeal already decided");
    }
    Instant now = clock.instant();
    sanctions.decideAppeal(appealId, decision.name(), actor.userId(), now);
    if (decision == AppealDecision.OVERTURNED) {
      sanctions
          .lock(appeal.sanctionId())
          .filter(row -> ACTIVE.equals(row.status()))
          .ifPresent(row -> liftRow(actor, row, now));
    }
    audit.record(actor, "TRUST_APPEAL_DECIDED", "trust_appeal", appealId, decision.name());
    return new AppealView(appealId, appeal.sanctionId(), decision.name(), appeal.createdAt());
  }

  private void liftRow(Actor actor, SanctionRow row, Instant now) {
    sanctions.lift(row.id(), actor.userId(), now);
    audit.record(actor, "TRUST_SANCTION_LIFTED", "trust_sanction", row.id(), LIFTED);
    publish(row, false, now);
  }

  /** Product sanctions are owned by the seller; account sanctions by the account itself. */
  private NewSanction resolveTarget(SanctionRequest request) {
    if (request.subjectType() == SubjectType.PRODUCT) {
      TrustSubjects.ProductRef product =
          subjects.product(request.targetPublicId()).orElseThrow(TrustErrors::notFound);
      return sanction(request, product.sellerId(), product.id());
    }
    long userId = subjects.userId(request.targetPublicId()).orElseThrow(TrustErrors::notFound);
    return sanction(request, userId, null);
  }

  private static NewSanction sanction(SanctionRequest request, long owner, Long productId) {
    return new NewSanction(
        request.subjectType(),
        owner,
        productId,
        request.kind(),
        request.reason(),
        null,
        null,
        request.expiresAt());
  }

  /**
   * Every issue path (direct and report decisions) gets the policy expiry, whatever the caller
   * sent.
   */
  private static NewSanction withFixedExpiry(NewSanction s, Instant now) {
    Instant fixed = TrustPolicy.fixedExpiry(s.kind(), now);
    if (fixed == null) {
      return s;
    }
    return new NewSanction(
        s.subjectType(),
        s.subjectUserId(),
        s.productId(),
        s.kind(),
        s.reason(),
        s.reportId(),
        s.takedownId(),
        fixed);
  }

  private void publish(SanctionRow row, boolean active, Instant now) {
    UUID product = row.subjectType() == SubjectType.PRODUCT ? row.targetPublicId() : null;
    events.publishEvent(
        new TrustEnforcementChanged(row.subjectUserId(), row.kind(), product, active, now));
  }
}
