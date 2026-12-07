package com.kovil.trust.internal;

import com.kovil.shared.id.Ids;
import com.kovil.shared.security.Actor;
import com.kovil.shared.web.Limit;
import com.kovil.trust.api.SanctionKind;
import com.kovil.trust.api.TrustDtos.CounterNoticeRequest;
import com.kovil.trust.api.TrustDtos.SubjectType;
import com.kovil.trust.api.TrustDtos.TakedownNotice;
import com.kovil.trust.api.TrustDtos.TakedownStatus;
import com.kovil.trust.api.TrustDtos.TakedownView;
import com.kovil.trust.internal.TrustTakedownRepository.TakedownRow;
import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Notice-and-takedown: public intake, staff decision, seller counter-notice, restore. */
@Service
public class TrustTakedownService {

  private final TrustTakedownRepository takedowns;
  private final TrustSubjects subjects;
  private final TrustSanctionService sanctions;
  private final TrustAudit audit;
  private final Clock clock;

  TrustTakedownService(
      TrustTakedownRepository takedowns,
      TrustSubjects subjects,
      TrustSanctionService sanctions,
      TrustAudit audit,
      Clock clock) {
    this.takedowns = takedowns;
    this.subjects = subjects;
    this.sanctions = sanctions;
    this.audit = audit;
    this.clock = clock;
  }

  /** Anonymous rights-holder intake. Unknown product ids are NOT_FOUND. */
  @Transactional
  public TakedownView intake(TakedownNotice notice) {
    TrustPolicy.requireGoodFaith(notice.goodFaithAttested());
    TrustSubjects.ProductRef product =
        subjects.product(notice.productPublicId()).orElseThrow(TrustErrors::notFound);
    Instant now = clock.instant();
    UUID id = Ids.newUuidV7();
    takedowns.insert(id, notice, product.id(), now);
    audit.record(null, "TRUST_TAKEDOWN_RECEIVED", "trust_takedown", id, "RECEIVED");
    return new TakedownView(
        id, notice.productPublicId(), TakedownStatus.RECEIVED, notice.rightsBasis(), now, null);
  }

  /** Staff queue. Status is optional; null lists every takedown. */
  @Transactional(readOnly = true)
  public List<TakedownView> queue(TakedownStatus status, Integer limit) {
    return takedowns.queue(status, Limit.clamp(limit)).stream()
        .map(row -> TrustViews.takedown(row, row.status(), row.restoreAfter()))
        .toList();
  }

  /** Upholding a notice removes the listing at once, before any counter-notice. */
  @Transactional
  public TakedownView remove(Actor actor, UUID id) {
    TakedownRow row = lockInState(id, TakedownStatus.RECEIVED);
    Instant now = clock.instant();
    takedowns.update(id, TakedownStatus.REMOVED, now, null, actor.userId(), now);
    sanctions.issue(
        actor,
        new NewSanction(
            SubjectType.PRODUCT,
            row.sellerId(),
            row.productId(),
            SanctionKind.LISTING_REMOVAL,
            "Removed after IP takedown notice",
            null,
            id,
            null));
    audit.record(actor, "TRUST_TAKEDOWN_REMOVED", "trust_takedown", id, "REMOVED");
    return TrustViews.takedown(row, TakedownStatus.REMOVED, null);
  }

  @Transactional
  public TakedownView reject(Actor actor, UUID id) {
    TakedownRow row = lockInState(id, TakedownStatus.RECEIVED);
    Instant now = clock.instant();
    takedowns.update(id, TakedownStatus.REJECTED, null, null, actor.userId(), now);
    audit.record(actor, "TRUST_TAKEDOWN_REJECTED", "trust_takedown", id, "REJECTED");
    return TrustViews.takedown(row, TakedownStatus.REJECTED, null);
  }

  /** Only the product's seller may counter-notice, and only after removal. */
  @Transactional
  public TakedownView counterNotice(Actor actor, UUID id, CounterNoticeRequest request) {
    TrustPolicy.requireConsent(request.consentJurisdiction());
    TakedownRow row = takedowns.lock(id).orElseThrow(TrustErrors::notFound);
    if (row.sellerId() != actor.userId()) {
      throw TrustErrors.notFound();
    }
    requireState(row, TakedownStatus.REMOVED);
    Instant now = clock.instant();
    Instant restoreAfter = TrustPolicy.restoreAfter(now);
    takedowns.update(id, TakedownStatus.COUNTER_NOTICED, null, restoreAfter, actor.userId(), now);
    takedowns.insertCounterNotice(id, actor.userId(), request.statement(), now);
    audit.record(actor, "TRUST_COUNTER_NOTICE_FILED", "trust_takedown", id, "COUNTER_NOTICED");
    return TrustViews.takedown(row, TakedownStatus.COUNTER_NOTICED, restoreAfter);
  }

  /** Restores a withdrawn notice at once, or a counter-noticed one after the window. */
  @Transactional
  public TakedownView restore(Actor actor, UUID id) {
    TakedownRow row = takedowns.lock(id).orElseThrow(TrustErrors::notFound);
    Instant now = clock.instant();
    if (!TrustPolicy.restoreAllowed(row.status(), row.restoreAfter(), now)) {
      throw TrustErrors.conflict("Listing cannot be restored yet");
    }
    takedowns.update(id, TakedownStatus.RESTORED, null, null, actor.userId(), now);
    sanctions.liftForTakedown(actor, id);
    audit.record(actor, "TRUST_TAKEDOWN_RESTORED", "trust_takedown", id, "RESTORED");
    return TrustViews.takedown(row, TakedownStatus.RESTORED, null);
  }

  private TakedownRow lockInState(UUID id, TakedownStatus expected) {
    TakedownRow row = takedowns.lock(id).orElseThrow(TrustErrors::notFound);
    requireState(row, expected);
    return row;
  }

  private static void requireState(TakedownRow row, TakedownStatus expected) {
    if (row.status() != expected) {
      throw TrustErrors.conflict("Takedown must be " + expected + " for this action");
    }
  }
}
