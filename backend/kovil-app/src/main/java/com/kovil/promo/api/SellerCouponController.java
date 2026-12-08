package com.kovil.promo.api;

import com.kovil.catalog.api.CatalogPermissions;
import com.kovil.promo.api.PromoDtos.CreatedCoupon;
import com.kovil.promo.api.PromoDtos.SellerCouponRequest;
import com.kovil.promo.api.PromoDtos.SellerCouponView;
import com.kovil.promo.internal.SellerCouponService;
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

/** Seller center coupons: list with counters, create, and stop (new issuance only). */
@RestController
@RequestMapping("/v1/seller/coupons")
public class SellerCouponController {

  private static final String WRITE = "hasAuthority('" + CatalogPermissions.PRODUCT_WRITE + "')";

  private final SellerCouponService coupons;

  public SellerCouponController(SellerCouponService coupons) {
    this.coupons = coupons;
  }

  @GetMapping
  @PreAuthorize(WRITE)
  public List<SellerCouponView> list(Authentication authentication) {
    return coupons.list(Actor.from(authentication).userId());
  }

  @PostMapping
  @PreAuthorize(WRITE)
  @ResponseStatus(HttpStatus.CREATED)
  public CreatedCoupon create(
      Authentication authentication, @RequestBody SellerCouponRequest request) {
    return coupons.create(Actor.from(authentication), request);
  }

  @PostMapping("/{id}/stop")
  @PreAuthorize(WRITE)
  public SellerCouponView stop(Authentication authentication, @PathVariable UUID id) {
    return coupons.stop(Actor.from(authentication), id);
  }
}
