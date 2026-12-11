package com.kovil.loyalty.internal;

/**
 * Review points from benefits.points.* (관-02): a share of the paid amount, capped. Under the floor
 * only text reviews earn; a photo review earns at or above it.
 */
record ReviewPointsRule(long ratePercent, long maxPoints, long textOnlyBelowKrw) {

  long points(long paidKrw, boolean withPhoto, boolean textQualifies) {
    boolean eligible = textQualifies || (withPhoto && paidKrw >= textOnlyBelowKrw);
    if (!eligible) {
      return 0L;
    }
    return Math.min(paidKrw * ratePercent / 100L, maxPoints);
  }
}
