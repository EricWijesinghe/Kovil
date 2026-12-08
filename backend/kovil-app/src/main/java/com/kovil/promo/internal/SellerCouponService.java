package com.kovil.promo.internal;

import com.kovil.audit.AuditEvent;
import com.kovil.audit.AuditWriter;
import com.kovil.promo.api.PromoDtos.CreateCouponRequest;
import com.kovil.promo.api.PromoDtos.CreatedCoupon;
import com.kovil.promo.api.PromoDtos.SellerCouponRequest;
import com.kovil.promo.api.PromoDtos.SellerCouponView;
import com.kovil.shared.security.Actor;
import com.kovil.shared.web.ApiException;
import com.kovil.shared.web.ErrorCode;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Seller-funded coupons on the seller center. Every seller sees and stops only their own. */
@Service
public class SellerCouponService {

  static final int LIST_LIMIT = 200;

  private final PromoRepository repo;
  private final PromoAdminService admin;
  private final AuditWriter audit;

  SellerCouponService(PromoRepository repo, PromoAdminService admin, AuditWriter audit) {
    this.repo = repo;
    this.admin = admin;
    this.audit = audit;
  }

  @Transactional(readOnly = true)
  public List<SellerCouponView> list(long sellerId) {
    return repo.sellerCoupons(sellerId, LIST_LIMIT).stream()
        .map(
            s ->
                new SellerCouponView(
                    PromoAdminService.toView(s.coupon()),
                    s.issued(),
                    s.used(),
                    s.totalDiscountKrw(),
                    s.orderSalesKrw()))
        .toList();
  }

  /** Funding is forced to SELLER and the seller is the signed-in user; the body cannot set them. */
  @Transactional
  public CreatedCoupon create(Actor actor, SellerCouponRequest r) {
    CreateCouponRequest request =
        new CreateCouponRequest(
            r.name(),
            null,
            "SELLER",
            actor.userId(),
            r.kind(),
            r.valueKrw(),
            r.percent(),
            r.capKrw(),
            r.minSpendKrw(),
            r.startsAt(),
            r.endsAt(),
            null,
            r.totalQuota(),
            r.issuance());
    return admin.create(actor, request);
  }

  /** Stops new issuance only. Coupons already held stay usable until they expire. */
  @Transactional
  public SellerCouponView stop(Actor actor, UUID id) {
    long sellerId = actor.userId();
    CouponRow before =
        repo.findById(id)
            .filter(c -> c.sellerUserId() != null && c.sellerUserId() == sellerId)
            .orElseThrow(SellerCouponService::notFound);
    if (repo.stopSellerCoupon(id, sellerId) > 0) {
      audit.append(
          new AuditEvent(
              sellerId,
              actor.highestRole().orElse(null),
              "COUPON_STOPPED",
              "promo_coupon",
              id.toString(),
              null,
              "{\"status\":\"" + before.status() + "\"}",
              "{\"status\":\"STOPPED\"}"));
    }
    return list(sellerId).stream()
        .filter(v -> v.coupon().id().equals(id))
        .findFirst()
        .orElseThrow(SellerCouponService::notFound);
  }

  private static ApiException notFound() {
    return new ApiException(HttpStatus.NOT_FOUND, ErrorCode.NOT_FOUND, "Coupon not found");
  }
}
