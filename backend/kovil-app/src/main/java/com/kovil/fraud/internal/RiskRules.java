package com.kovil.fraud.internal;

import com.kovil.fraud.api.FraudAction;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/** Rule-based risk score. Each rule adds points and a signal code; the total is capped at 100. */
final class RiskRules {

  static final int REVIEW_AT = 50;
  static final int BLOCK_AT = 80;
  private static final int MAX_SCORE = 100;
  private static final long HIGH_VALUE_KRW = 300_000L;
  private static final long NEW_ACCOUNT_DAYS = 7L;

  private RiskRules() {}

  /**
   * Count thresholds and enabled switches per signal (fraud.rule.* settings). A disabled signal
   * contributes nothing and is never reported.
   */
  record Thresholds(
      int velocityHigh,
      int velocityElevated,
      int deviceHigh,
      int deviceElevated,
      int ipHigh,
      Set<String> disabled) {

    static final Thresholds DEFAULTS = new Thresholds(5, 3, 3, 2, 5, Set.of());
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
    return new RiskResult(score, actionFor(score), List.copyOf(signals));
  }

  static FraudAction actionFor(int score) {
    if (score >= BLOCK_AT) {
      return FraudAction.BLOCK;
    }
    return score >= REVIEW_AT ? FraudAction.REVIEW : FraudAction.ALLOW;
  }

  private static int velocity(RiskFacts f, Thresholds t, List<String> out) {
    if (on(t, "velocity_high") && f.ordersLastHour() >= t.velocityHigh()) {
      out.add("VELOCITY_HIGH");
      return 30;
    }
    if (on(t, "velocity_elevated") && f.ordersLastHour() >= t.velocityElevated()) {
      out.add("VELOCITY_ELEVATED");
      return 15;
    }
    return 0;
  }

  private static int deviceReuse(RiskFacts f, Thresholds t, List<String> out) {
    if (on(t, "device_reuse_high") && f.deviceBuyers() >= t.deviceHigh()) {
      out.add("DEVICE_REUSE_HIGH");
      return 25;
    }
    if (on(t, "device_reuse_elevated") && f.deviceBuyers() >= t.deviceElevated()) {
      out.add("DEVICE_REUSE_ELEVATED");
      return 10;
    }
    return 0;
  }

  private static int ipReuse(RiskFacts f, Thresholds t, List<String> out) {
    if (on(t, "ip_reuse_high") && f.ipBuyers() >= t.ipHigh()) {
      out.add("IP_REUSE_HIGH");
      return 15;
    }
    return 0;
  }

  private static int newAccountHighValue(RiskFacts f, Thresholds t, List<String> out) {
    if (on(t, "new_account_high_value")
        && f.accountAgeDays() < NEW_ACCOUNT_DAYS
        && f.orderTotalKrw() >= HIGH_VALUE_KRW) {
      out.add("NEW_ACCOUNT_HIGH_VALUE");
      return 30;
    }
    return 0;
  }

  private static int geoMismatch(RiskFacts f, Thresholds t, List<String> out) {
    if (on(t, "geo_mismatch") && f.geoMismatch()) {
      out.add("GEO_MISMATCH");
      return 20;
    }
    return 0;
  }

  private static int couponAbuse(RiskFacts f, Thresholds t, List<String> out) {
    if (on(t, "coupon_abuse") && f.couponUses30d() >= 3) {
      out.add("COUPON_ABUSE");
      return 25;
    }
    return 0;
  }

  private static boolean on(Thresholds t, String signal) {
    return !t.disabled().contains(signal);
  }
}
