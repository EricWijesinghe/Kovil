package com.kovil.promo.api;

import static com.kovil.promo.api.PromoPermissions.PROMO_MANAGE;
import static com.kovil.promo.api.PromoPermissions.PROMO_READ;

import com.kovil.promo.api.PromoDtos.CouponView;
import com.kovil.promo.api.PromoDtos.CreateCouponRequest;
import com.kovil.promo.api.PromoDtos.CreatedCoupon;
import com.kovil.promo.api.PromoDtos.IssueRequest;
import com.kovil.promo.api.PromoDtos.IssueResult;
import com.kovil.promo.api.PromoDtos.SellerReview;
import com.kovil.promo.api.PromoDtos.StatusRequest;
import com.kovil.promo.internal.PromoAdminService;
import com.kovil.shared.security.Actor;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** Staff coupon administration: define, list, pause or resume, and issue to users. */
@RestController
@RequestMapping("/v1/admin/coupons")
class PromoAdminController {

  private static final String MANAGE = "hasAuthority('" + PROMO_MANAGE + "')";
  private static final String READ = "hasAnyAuthority('" + PROMO_READ + "','" + PROMO_MANAGE + "')";

  private final PromoAdminService admin;

  PromoAdminController(PromoAdminService admin) {
    this.admin = admin;
  }

  /** Percent coupons above the review threshold (70%), waiting for staff review. */
  @GetMapping("/review")
  @PreAuthorize(READ)
  List<CouponView> needingReview() {
    return admin.needingReview();
  }

  @GetMapping
  @PreAuthorize(READ)
  List<CouponView> list() {
    return admin.list();
  }

  @PostMapping
  @PreAuthorize(MANAGE)
  @ResponseStatus(HttpStatus.CREATED)
  CreatedCoupon create(Authentication authentication, @RequestBody CreateCouponRequest request) {
    return admin.create(Actor.from(authentication), request);
  }

  @PatchMapping("/{id}")
  @PreAuthorize(MANAGE)
  CouponView setStatus(
      Authentication authentication, @PathVariable UUID id, @RequestBody StatusRequest request) {
    return admin.setStatus(Actor.from(authentication), id, request.status());
  }

  @GetMapping("/seller-review")
  @PreAuthorize(READ)
  SellerReview sellerReview() {
    return admin.sellerReview();
  }

  /** Stops a seller-funded coupon (ADM-15; ADM-11 reuses it for platform-wide stops). */
  @PostMapping("/{id}/stop")
  @PreAuthorize(MANAGE)
  CouponView stop(Authentication authentication, @PathVariable UUID id) {
    return admin.stop(Actor.from(authentication), id);
  }

  @PostMapping("/{id}/issue")
  @PreAuthorize(MANAGE)
  IssueResult issue(
      Authentication authentication, @PathVariable UUID id, @RequestBody IssueRequest request) {
    return admin.issue(Actor.from(authentication), id, request.userIds());
  }
}
