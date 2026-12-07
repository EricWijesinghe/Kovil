package com.kovil.order.api;

import com.kovil.review.api.ReviewPurchasePort;
import com.kovil.shared.security.Actor;
import java.util.UUID;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** Buyer-side review gate: is the caller a verified buyer of this product (delivered line). */
@RestController
@RequestMapping("/v1/me")
public class ReviewEligibilityController {

  private static final String PLACE = "hasAuthority('" + OrderPermissions.ORDER_PLACE + "')";

  /** orderId and sellerOrderId are set only when eligible. */
  public record ReviewEligibility(boolean eligible, UUID orderId, UUID sellerOrderId) {}

  private final ReviewPurchasePort purchases;

  public ReviewEligibilityController(ReviewPurchasePort purchases) {
    this.purchases = purchases;
  }

  @GetMapping("/review-eligibility")
  @PreAuthorize(PLACE)
  public ReviewEligibility get(Authentication authentication, @RequestParam UUID productId) {
    long buyer = Actor.from(authentication).userId();
    return purchases
        .findDeliveredPurchase(buyer, productId)
        .map(p -> new ReviewEligibility(true, p.orderId(), p.sellerOrderId()))
        .orElse(new ReviewEligibility(false, null, null));
  }
}
