package com.kovil.order.api;

import com.kovil.review.api.ReviewPurchasePort;
import com.kovil.review.api.ReviewStatusPort;
import com.kovil.shared.security.Actor;
import com.kovil.system.api.ReviewPointsRule;
import com.kovil.system.api.SettingValues;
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

  /**
   * orderId, sellerOrderId, paidKrw and the points preview are set only when eligible; reason only
   * when not eligible. textPoints/photoPoints: what a review earns without and with a photo once
   * the body has minChars characters (관-02).
   */
  public record ReviewEligibility(
      boolean eligible,
      UUID orderId,
      UUID sellerOrderId,
      String reason,
      Long paidKrw,
      Long textPoints,
      Long photoPoints,
      Integer minChars) {

    static ReviewEligibility ineligible(String reason) {
      return new ReviewEligibility(false, null, null, reason, null, null, null, null);
    }

    static ReviewEligibility of(ReviewPurchasePort.DeliveredPurchase p, ReviewPointsRule rule) {
      int minChars = Math.toIntExact(rule.minChars());
      return new ReviewEligibility(
          true,
          p.orderId(),
          p.sellerOrderId(),
          null,
          p.paidKrw(),
          rule.points(p.paidKrw(), false, minChars),
          rule.points(p.paidKrw(), true, minChars),
          minChars);
    }
  }

  private final ReviewPurchasePort purchases;
  private final ReviewStatusPort reviewStatus;
  private final SettingValues settings;

  public ReviewEligibilityController(
      ReviewPurchasePort purchases, ReviewStatusPort reviewStatus, SettingValues settings) {
    this.purchases = purchases;
    this.reviewStatus = reviewStatus;
    this.settings = settings;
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
        .map(p -> ReviewEligibility.of(p, ReviewPointsRule.from(settings)))
        .orElse(ReviewEligibility.ineligible(NOT_PURCHASED));
  }
}
