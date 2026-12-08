package com.kovil.fraud.internal;

import com.kovil.fraud.api.FraudAction;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Rule-based risk score. Each rule adds weighted points and a signal code; the total is capped at
 * 100.
 */
final class RiskRules {

  static final int REVIEW_AT = 50;
  static final int BLOCK_AT = 80;
  private static final int MAX_SCORE = 100;
  private static final double DEFAULT_WEIGHT = 1.0;
  private static final long HIGH_VALUE_KRW = 300_000L;
  private static final long NEW_ACCOUNT_DAYS = 7L;

  private RiskRules() {}

  /**
   * Registry-driven knobs (control center 2.13). Count thresholds and enabled switches per signal
   * (fraud.rule.*), a weight per signal that scales its base points (fraud.rule.*.weight), and the
   * scores at which an order is held for review or blocked. A disabled signal contributes nothing
   * and is never reported.
   */
  record Thresholds(
      int velocityHigh,
      int velocityElevated,
      int deviceHigh,
      int deviceElevated,
      int ipHigh,
      Set<String> disabled,
      Map<String, Double> weights,
      int reviewAt,
      int blockAt) {

    static final Thresholds DEFAULTS =
        new Thresholds(5, 3, 3, 2, 5, Set.of(), Map.of(), REVIEW_AT, BLOCK_AT);

    Thresholds {
      disabled = Set.copyOf(disabled);
      weights = Map.copyOf(weights);
    }

    /** Count thresholds with default weights and review and block scores. */
    Thresholds(
        int velocityHigh,
        int velocityElevated,
        int deviceHigh,
        int deviceElevated,
        int ipHigh,
        Set<String> disabled) {
      this(
          velocityHigh,
          velocityElevated,
          deviceHigh,
          deviceElevated,
          ipHigh,
          disabled,
          Map.of(),
          REVIEW_AT,
          BLOCK_AT);
    }

    double weight(String signal) {
      return weights.getOrDefault(signal, DEFAULT_WEIGHT);
    }
  }

  static RiskResult score(RiskFacts f) {
    return score(f, Thresholds.DEFAULTS);
  }

  static RiskResult score(RiskFacts f, Thresholds t) {
    List<String> signals = new ArrayList<>();
    int points =
        velocity(f, t, signals)
            + deviceReuse(f, t, signals)
            + ipReuse(f, t, signals)
            + newAccountHighValue(f, t, signals)
            + geoMismatch(f, t, signals)
            + couponAbuse(f, t, signals);
    int score = Math.min(points, MAX_SCORE);
    return new RiskResult(score, actionFor(score, t), List.copyOf(signals));
  }

  static FraudAction actionFor(int score) {
    return actionFor(score, Thresholds.DEFAULTS);
  }

  static FraudAction actionFor(int score, Thresholds t) {
    if (score >= t.blockAt()) {
      return FraudAction.BLOCK;
    }
    return score >= t.reviewAt() ? FraudAction.REVIEW : FraudAction.ALLOW;
  }

  /** Base points scaled by the signal's registry weight, rounded to whole points. */
  private static int weighted(Thresholds t, String signal, int basePoints) {
    return (int) Math.round(basePoints * t.weight(signal));
  }

  private static int velocity(RiskFacts f, Thresholds t, List<String> out) {
    if (on(t, "velocity_high") && f.ordersLastHour() >= t.velocityHigh()) {
      out.add("VELOCITY_HIGH");
      return weighted(t, "velocity_high", 30);
    }
    if (on(t, "velocity_elevated") && f.ordersLastHour() >= t.velocityElevated()) {
      out.add("VELOCITY_ELEVATED");
      return weighted(t, "velocity_elevated", 15);
    }
    return 0;
  }

  private static int deviceReuse(RiskFacts f, Thresholds t, List<String> out) {
    if (on(t, "device_reuse_high") && f.deviceBuyers() >= t.deviceHigh()) {
      out.add("DEVICE_REUSE_HIGH");
      return weighted(t, "device_reuse_high", 25);
    }
    if (on(t, "device_reuse_elevated") && f.deviceBuyers() >= t.deviceElevated()) {
      out.add("DEVICE_REUSE_ELEVATED");
      return weighted(t, "device_reuse_elevated", 10);
    }
    return 0;
  }

  private static int ipReuse(RiskFacts f, Thresholds t, List<String> out) {
    if (on(t, "ip_reuse_high") && f.ipBuyers() >= t.ipHigh()) {
      out.add("IP_REUSE_HIGH");
      return weighted(t, "ip_reuse_high", 15);
    }
    return 0;
  }

  private static int newAccountHighValue(RiskFacts f, Thresholds t, List<String> out) {
    if (on(t, "new_account_high_value")
        && f.accountAgeDays() < NEW_ACCOUNT_DAYS
        && f.orderTotalKrw() >= HIGH_VALUE_KRW) {
      out.add("NEW_ACCOUNT_HIGH_VALUE");
      return weighted(t, "new_account_high_value", 30);
    }
    return 0;
  }

  private static int geoMismatch(RiskFacts f, Thresholds t, List<String> out) {
    if (on(t, "geo_mismatch") && f.geoMismatch()) {
      out.add("GEO_MISMATCH");
      return weighted(t, "geo_mismatch", 20);
    }
    return 0;
  }

  private static int couponAbuse(RiskFacts f, Thresholds t, List<String> out) {
    if (on(t, "coupon_abuse") && f.couponUses30d() >= 3) {
      out.add("COUPON_ABUSE");
      return weighted(t, "coupon_abuse", 25);
    }
    return 0;
  }

  private static boolean on(Thresholds t, String signal) {
    return !t.disabled().contains(signal);
  }
}
