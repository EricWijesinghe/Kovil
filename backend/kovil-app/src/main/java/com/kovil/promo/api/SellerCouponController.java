package com.kovil.promo.api;

import com.kovil.catalog.api.CatalogPermissions;
import com.kovil.promo.api.PromoDtos.CouponView;
import com.kovil.promo.api.PromoDtos.CreateCouponRequest;
import com.kovil.promo.api.PromoDtos.CreatedCoupon;
import com.kovil.promo.api.PromoDtos.IssueRequest;
import com.kovil.promo.api.PromoDtos.IssueResult;
import com.kovil.promo.internal.PromoSellerService;
import com.kovil.shared.security.Actor;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** Seller coupons: create, list, stop issuing, and distribute to users. Scoped to the seller. */
@RestController
@RequestMapping("/v1/seller/coupons")
public class SellerCouponController {

  private static final String WRITE = "hasAuthority('" + CatalogPermissions.PRODUCT_WRITE + "')";

  private final PromoSellerService sellers;

  public SellerCouponController(PromoSellerService sellers) {
    this.sellers = sellers;
  }

  @GetMapping
  @PreAuthorize(WRITE)
  public List<CouponView> list(Authentication authentication) {
    return sellers.list(Actor.from(authentication).userId());
  }

  @PostMapping
  @PreAuthorize(WRITE)
  @ResponseStatus(HttpStatus.CREATED)
  public CreatedCoupon create(
      Authentication authentication, @RequestBody CreateCouponRequest request) {
    return sellers.create(Actor.from(authentication), request);
  }

  @PostMapping("/{couponId}/stop")
  @PreAuthorize(WRITE)
  public CouponView stop(Authentication authentication, @PathVariable UUID couponId) {
    return sellers.stop(Actor.from(authentication), couponId);
  }

  @PostMapping("/{couponId}/distribute")
  @PreAuthorize(WRITE)
  public IssueResult distribute(
      Authentication authentication,
      @PathVariable UUID couponId,
      @RequestBody IssueRequest request) {
    return sellers.distribute(Actor.from(authentication), couponId, request.userIds());
  }
}
