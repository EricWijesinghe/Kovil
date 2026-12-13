package com.kovil.promo.internal;

import com.kovil.audit.AuditEvent;
import com.kovil.audit.AuditWriter;
import com.kovil.promo.api.PromoDtos.CouponView;
import com.kovil.promo.api.PromoDtos.CreateCouponRequest;
import com.kovil.promo.api.PromoDtos.CreatedCoupon;
import com.kovil.promo.api.PromoDtos.IssueResult;
import com.kovil.shared.security.Actor;
import com.kovil.shared.web.ApiException;
import com.kovil.shared.web.ErrorCode;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Seller-owned coupons. Every write is scoped to the seller's own coupons. Stopping issuance only
 * closes new claims, follows and distributions; coupons already in wallets keep working.
 */
@Service
public class PromoSellerService {

  private static final String DISTRIBUTION = "DISTRIBUTION";

  private final PromoAdminService admin;
  private final PromoRepository repo;
  private final AuditWriter audit;
  private final SellerCouponsFlag flag;

  PromoSellerService(
      PromoAdminService admin, PromoRepository repo, AuditWriter audit, SellerCouponsFlag flag) {
    this.admin = admin;
    this.repo = repo;
    this.audit = audit;
    this.flag = flag;
  }

  /** Seller coupon: funded by the seller, always code-generated, and a percent needs a cap. */
  @Transactional
  public CreatedCoupon create(Actor actor, CreateCouponRequest request) {
    flag.requireEnabled();
    if ("PERCENT".equals(request.kind()) && request.capKrw() == null) {
      throw new ApiException(
          HttpStatus.UNPROCESSABLE_CONTENT,
          ErrorCode.VALIDATION_FAILED,
          "A percent coupon needs a max discount (capKrw)");
    }
    CreateCouponRequest scoped =
        new CreateCouponRequest(
            request.name(),
            null,
            "SELLER",
            actor.userId(),
            request.kind(),
            request.valueKrw(),
            request.percent(),
            request.capKrw(),
            request.minSpendKrw(),
            request.startsAt(),
            request.endsAt(),
            request.perUserLimit(),
            request.totalQuota(),
            request.issuanceMode(),
            request.targetProductIds());
    return admin.create(actor, scoped);
  }

  @Transactional(readOnly = true)
  public List<CouponView> list(long sellerUserId) {
    flag.requireEnabled();
    return repo.listBySeller(sellerUserId, PromoAdminService.LIST_LIMIT).stream()
        .map(PromoAdminService::toView)
        .toList();
  }

  /** Closes new issuance on one of the seller's coupons. Held coupons stay usable to expiry. */
  @Transactional
  public CouponView stop(Actor actor, UUID couponId) {
    flag.requireEnabled();
    owned(actor.userId(), couponId);
    repo.setIssuanceOpen(couponId, false);
    audit.append(
        new AuditEvent(
            actor.userId(),
            actor.highestRole().orElse(null),
            "COUPON_ISSUANCE_STOPPED",
            "promo_coupon",
            couponId.toString(),
            null,
            "{\"issuanceOpen\":true}",
            "{\"issuanceOpen\":false}"));
    return PromoAdminService.toView(repo.findById(couponId).orElseThrow());
  }

  /** Sends a DISTRIBUTION-mode coupon to the given users while its issuance is open. */
  @Transactional
  public IssueResult distribute(Actor actor, UUID couponId, List<Long> userIds) {
    flag.requireEnabled();
    CouponRow coupon = owned(actor.userId(), couponId);
    if (!DISTRIBUTION.equals(coupon.issuanceMode()) || !coupon.issuanceOpen()) {
      throw new ApiException(
          HttpStatus.CONFLICT,
          ErrorCode.COUPON_NOT_APPLICABLE,
          "Coupon is not open for distribution");
    }
    return admin.issue(actor, couponId, userIds);
  }

  /** The seller's own coupon, or 404 so other sellers cannot probe for ids. */
  private CouponRow owned(long sellerUserId, UUID couponId) {
    return repo.findById(couponId)
        .filter(c -> c.sellerUserId() != null && c.sellerUserId() == sellerUserId)
        .orElseThrow(
            () -> new ApiException(HttpStatus.NOT_FOUND, ErrorCode.NOT_FOUND, "Coupon not found"));
  }
}
