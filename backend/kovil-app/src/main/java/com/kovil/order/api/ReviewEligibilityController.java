package com.kovil.order.api;

import com.kovil.review.api.ReviewPurchasePort;
import com.kovil.review.api.ReviewStatusPort;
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

  static final String ALREADY_REVIEWED = "ALREADY_REVIEWED";
  static final String NOT_PURCHASED = "NOT_PURCHASED";

  /** orderId and sellerOrderId are set only when eligible; reason only when not eligible. */
  public record ReviewEligibility(
      boolean eligible, UUID orderId, UUID sellerOrderId, String reason) {

    static ReviewEligibility ineligible(String reason) {
      return new ReviewEligibility(false, null, null, reason);
    }
  }

  private final ReviewPurchasePort purchases;
  private final ReviewStatusPort reviewStatus;

  public ReviewEligibilityController(ReviewPurchasePort purchases, ReviewStatusPort reviewStatus) {
    this.purchases = purchases;
    this.reviewStatus = reviewStatus;
  }

  @GetMapping("/review-eligibility")
  @PreAuthorize(PLACE)
  public ReviewEligibility get(Authentication authentication, @RequestParam UUID productId) {
    long buyer = Actor.from(authentication).userId();
    if (reviewStatus.hasReviewed(buyer, productId)) {
      return ReviewEligibility.ineligible(ALREADY_REVIEWED);
    }
    return purchases
        .findDeliveredPurchase(buyer, productId)
        .map(p -> new ReviewEligibility(true, p.orderId(), p.sellerOrderId(), null))
        .orElse(ReviewEligibility.ineligible(NOT_PURCHASED));
  }
}
