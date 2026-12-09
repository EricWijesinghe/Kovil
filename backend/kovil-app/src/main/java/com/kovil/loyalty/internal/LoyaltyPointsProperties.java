package com.kovil.loyalty.internal;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Points rules that stay in configuration (issue 320). Earn amounts, the daily comment cap and the
 * validity period live in the admin-edited points_policy row. Purchase accrual stays off until the
 * product decision (issue 290).
 */
@ConfigurationProperties("kovil.loyalty.points")
public record LoyaltyPointsProperties(
    boolean purchaseAccrualEnabled,
    Long minUsePoints,
    Integer reviewMinChars,
    Integer reclaimWindowDays) {

  static final long SPEND_FLOOR_POINTS = 1_000L;

  public LoyaltyPointsProperties {
    minUsePoints = minUsePoints == null ? SPEND_FLOOR_POINTS : minUsePoints;
    reviewMinChars = reviewMinChars == null ? 20 : reviewMinChars;
    reclaimWindowDays = reclaimWindowDays == null ? 30 : reclaimWindowDays;
    if (minUsePoints < SPEND_FLOOR_POINTS) {
      throw new IllegalArgumentException(
          "kovil.loyalty.points.min-use-points must be at least " + SPEND_FLOOR_POINTS);
    }
    if (reclaimWindowDays < 0 || reviewMinChars < 0) {
      throw new IllegalArgumentException("kovil.loyalty.points limits must not be negative");
    }
  }
}
