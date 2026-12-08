package com.kovil.loyalty.internal;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Points policy (issue 320). Defaults follow spec 2.14; the admin Points screen can override them
 * through configuration. Purchase accrual stays off until the product decision (issue 290).
 */
@ConfigurationProperties("kovil.loyalty.points")
public record LoyaltyPointsProperties(
    boolean purchaseAccrualEnabled,
    Long minUsePoints,
    Long reviewTextPoints,
    Long reviewPhotoPoints,
    Integer reviewMinChars,
    Long ootdPoints,
    Long commentPoints,
    Integer commentDailyMax,
    Integer reclaimWindowDays) {

  static final long SPEND_FLOOR_POINTS = 1_000L;

  public LoyaltyPointsProperties {
    minUsePoints = minUsePoints == null ? SPEND_FLOOR_POINTS : minUsePoints;
    reviewTextPoints = reviewTextPoints == null ? 100L : reviewTextPoints;
    reviewPhotoPoints = reviewPhotoPoints == null ? 500L : reviewPhotoPoints;
    reviewMinChars = reviewMinChars == null ? 20 : reviewMinChars;
    ootdPoints = ootdPoints == null ? 1_000L : ootdPoints;
    commentPoints = commentPoints == null ? 10L : commentPoints;
    commentDailyMax = commentDailyMax == null ? 10 : commentDailyMax;
    reclaimWindowDays = reclaimWindowDays == null ? 30 : reclaimWindowDays;
    if (minUsePoints < SPEND_FLOOR_POINTS) {
      throw new IllegalArgumentException(
          "kovil.loyalty.points.min-use-points must be at least " + SPEND_FLOOR_POINTS);
    }
    if (reviewTextPoints < 0 || reviewPhotoPoints < 0 || ootdPoints < 0 || commentPoints < 0) {
      throw new IllegalArgumentException("kovil.loyalty.points amounts must not be negative");
    }
    if (commentDailyMax < 0 || reclaimWindowDays < 0 || reviewMinChars < 0) {
      throw new IllegalArgumentException("kovil.loyalty.points limits must not be negative");
    }
  }
}
