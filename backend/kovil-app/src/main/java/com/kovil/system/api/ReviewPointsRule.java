package com.kovil.system.api;

/**
 * Review points (improvement report 관-02): a share of the paid amount, capped. A text review earns
 * once the body reaches the minimum length; under the floor a photo alone does not earn, at or
 * above it a photo review earns without the text minimum. Values come from benefits.points.*.
 */
public record ReviewPointsRule(
    long ratePercent, long maxPoints, long textOnlyBelowKrw, long minChars) {

  public static ReviewPointsRule from(SettingValues settings) {
    return new ReviewPointsRule(
        settings.resolveLong(BenefitKeys.POINTS_RATE),
        settings.resolveLong(BenefitKeys.POINTS_MAX),
        settings.resolveLong(BenefitKeys.POINTS_TEXT_ONLY_BELOW),
        settings.resolveLong(BenefitKeys.POINTS_MIN_CHARS));
  }

  /** Points for a review of a line that cost {@code paidKrw}. Zero when it does not qualify. */
  public long points(long paidKrw, boolean withPhoto, int bodyLength) {
    boolean textQualifies = bodyLength >= minChars;
    boolean eligible = textQualifies || (withPhoto && paidKrw >= textOnlyBelowKrw);
    if (!eligible || paidKrw <= 0) {
      return 0L;
    }
    return Math.min(paidKrw * ratePercent / 100L, maxPoints);
  }
}
