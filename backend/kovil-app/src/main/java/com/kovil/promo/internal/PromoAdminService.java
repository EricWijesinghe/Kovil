package com.kovil.promo.internal;

import com.kovil.audit.AuditEvent;
import com.kovil.audit.AuditWriter;
import com.kovil.promo.api.PromoDtos.CouponView;
import com.kovil.promo.api.PromoDtos.CreateCouponRequest;
import com.kovil.promo.api.PromoDtos.CreatedCoupon;
import com.kovil.promo.api.PromoDtos.IssueResult;
import com.kovil.promo.api.PromoEvents.CouponIssued;
import com.kovil.shared.id.Ids;
import com.kovil.shared.security.Actor;
import com.kovil.shared.web.ApiException;
import com.kovil.shared.web.ErrorCode;
import java.time.Clock;
import java.util.List;
import java.util.UUID;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Staff coupon administration. Every change is audited in the same transaction. */
@Service
public class PromoAdminService {

  static final int LIST_LIMIT = 200;
  static final int MAX_ISSUE_BATCH = 1000;
  private static final String STATUS_ACTIVE = "ACTIVE";
  private static final String STATUS_PAUSED = "PAUSED";

  private final PromoRepository repo;
  private final ApplicationEventPublisher events;
  private final AuditWriter audit;
  private final Clock clock;

  PromoAdminService(
      PromoRepository repo, ApplicationEventPublisher events, AuditWriter audit, Clock clock) {
    this.repo = repo;
    this.events = events;
    this.audit = audit;
    this.clock = clock;
  }

  @Transactional(readOnly = true)
  public List<CouponView> list() {
    return repo.listAll(LIST_LIMIT).stream().map(PromoAdminService::toView).toList();
  }

  /** Returns the plain code once. Generated when the request carries none. */
  @Transactional
  public CreatedCoupon create(Actor actor, CreateCouponRequest request) {
    CouponSpec spec = CouponSpec.of(request);
    String code =
        request.code() == null || request.code().isBlank()
            ? CouponCodes.generate()
            : CouponCodes.normalize(request.code());
    if (!CouponCodes.isValid(code)) {
      throw new ApiException(
          HttpStatus.UNPROCESSABLE_CONTENT,
          ErrorCode.VALIDATION_FAILED,
          "code must be 4-32 of A-Z, 0-9, -");
    }
    UUID id = Ids.newUuidV7();
    try {
      repo.insertCoupon(id, CouponCodes.hash(code), spec, clock.instant());
    } catch (DuplicateKeyException e) {
      throw new ApiException(
          HttpStatus.CONFLICT,
          ErrorCode.VALIDATION_FAILED,
          "A coupon with this code already exists");
    }
    repo.insertTargets(id, spec.targetProductIds());
    audit(actor, "COUPON_CREATED", id, null, "{\"funding\":\"" + spec.funding() + "\"}");
    CouponView view = toView(repo.findById(id).orElseThrow());
    return new CreatedCoupon(view, code);
  }

  @Transactional
  public CouponView setStatus(Actor actor, UUID id, String status) {
    if (!STATUS_ACTIVE.equals(status) && !STATUS_PAUSED.equals(status)) {
      throw new ApiException(
          HttpStatus.UNPROCESSABLE_CONTENT,
          ErrorCode.VALIDATION_FAILED,
          "status must be ACTIVE or PAUSED");
    }
    CouponRow before = repo.findById(id).orElseThrow(PromoAdminService::notFound);
    repo.setStatus(id, status);
    audit(
        actor,
        "COUPON_STATUS",
        id,
        "{\"status\":\"" + before.status() + "\"}",
        "{\"status\":\"" + status + "\"}");
    return toView(repo.findById(id).orElseThrow());
  }

  /** Auto-issue: adds the coupon to each user's wallet. Users who already hold it are skipped. */
  @Transactional
  public IssueResult issue(Actor actor, UUID id, List<Long> userIds) {
    if (userIds == null || userIds.isEmpty() || userIds.size() > MAX_ISSUE_BATCH) {
      throw new ApiException(
          HttpStatus.UNPROCESSABLE_CONTENT,
          ErrorCode.VALIDATION_FAILED,
          "userIds must hold 1 to " + MAX_ISSUE_BATCH + " users");
    }
    repo.findById(id).orElseThrow(PromoAdminService::notFound);
    int issued = 0;
    for (long userId : userIds.stream().distinct().toList()) {
      if (repo.insertWallet(id, userId)) {
        issued++;
        events.publishEvent(new CouponIssued(id, userId));
      }
    }
    audit(actor, "COUPON_ISSUED", id, null, "{\"issued\":" + issued + "}");
    return new IssueResult(issued);
  }

  private void audit(Actor actor, String action, UUID target, String before, String after) {
    audit.append(
        new AuditEvent(
            actor.userId(),
            actor.highestRole().orElse(null),
            action,
            "promo_coupon",
            target.toString(),
            null,
            before,
            after));
  }

  private static ApiException notFound() {
    return new ApiException(HttpStatus.NOT_FOUND, ErrorCode.NOT_FOUND, "Coupon not found");
  }

  @Transactional(readOnly = true)
  public List<CouponView> needingReview() {
    return repo.listNeedingReview(LIST_LIMIT).stream().map(PromoAdminService::toView).toList();
  }

  static CouponView toView(CouponRow c) {
    return new CouponView(
        c.id(),
        c.name(),
        c.funding(),
        c.sellerUserId(),
        c.kind(),
        c.valueKrw(),
        c.percent(),
        c.capKrw(),
        c.minSpendKrw(),
        c.startsAt(),
        c.endsAt(),
        c.perUserLimit(),
        c.totalQuota(),
        c.redeemedCount(),
        c.status(),
        c.issuanceMode(),
        c.issuanceOpen(),
        c.needsReview(),
        c.targetProductIds());
  }
}
