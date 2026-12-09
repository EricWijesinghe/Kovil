package com.kovil.loyalty.internal;

/**
 * Admin-editable points policy (spec 2.14), stored in the points_policy singleton. Bounds mirror
 * the table checks so a bad update fails here with a clear message instead of a constraint error.
 */
record PointsPolicy(
    long minUsePoints,
    long reviewTextPoints,
    long reviewPhotoPoints,
    int reviewMinChars,
    long ootdPoints,
    long commentPoints,
    int commentDailyMax,
    int reclaimWindowDays,
    int expiryMonths) {

  static final long SPEND_FLOOR_POINTS = 1_000L;
  static final int MAX_EXPIRY_MONTHS = 36;

  PointsPolicy {
    if (minUsePoints < SPEND_FLOOR_POINTS) {
      throw LoyaltyErrors.invalid("min-use points must be at least " + SPEND_FLOOR_POINTS);
    }
    if (reviewTextPoints < 0 || reviewPhotoPoints < 0 || ootdPoints < 0 || commentPoints < 0) {
      throw LoyaltyErrors.invalid("points amounts must not be negative");
    }
    if (reviewMinChars < 0 || commentDailyMax < 0 || reclaimWindowDays < 0) {
      throw LoyaltyErrors.invalid("limits must not be negative");
    }
    if (expiryMonths < 1 || expiryMonths > MAX_EXPIRY_MONTHS) {
      throw LoyaltyErrors.invalid("validity must be 1 to " + MAX_EXPIRY_MONTHS + " months");
    }
  }
}
