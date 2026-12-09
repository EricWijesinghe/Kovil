package com.kovil.promo.api;

import com.kovil.catalog.api.CatalogPermissions;
import com.kovil.promo.api.PeriodDiscountDtos.CreateRequest;
import com.kovil.promo.api.PeriodDiscountDtos.View;
import com.kovil.promo.internal.PeriodDiscountService;
import com.kovil.shared.security.Actor;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** Seller time-limited price discounts on one of the seller's products. */
@RestController
@RequestMapping("/v1/seller/products/{productId}/discounts")
public class SellerDiscountController {

  private static final String WRITE = "hasAuthority('" + CatalogPermissions.PRODUCT_WRITE + "')";

  private final PeriodDiscountService discounts;

  public SellerDiscountController(PeriodDiscountService discounts) {
    this.discounts = discounts;
  }

  @GetMapping
  @PreAuthorize(WRITE)
  public List<View> list(Authentication authentication, @PathVariable UUID productId) {
    return discounts.list(Actor.from(authentication).userId(), productId);
  }

  @PostMapping
  @PreAuthorize(WRITE)
  @ResponseStatus(HttpStatus.CREATED)
  public View create(
      Authentication authentication,
      @PathVariable UUID productId,
      @RequestBody CreateRequest request) {
    return discounts.create(Actor.from(authentication).userId(), productId, request);
  }

  @DeleteMapping("/{discountId}")
  @PreAuthorize(WRITE)
  public View cancel(
      Authentication authentication, @PathVariable UUID productId, @PathVariable UUID discountId) {
    return discounts.cancel(Actor.from(authentication).userId(), productId, discountId);
  }
}
