package com.kovil.fraud.internal;

import com.kovil.fraud.api.FraudAction;
import java.util.ArrayList;
import java.util.List;

/** Rule-based risk score. Each rule adds points and a signal code; the total is capped at 100. */
final class RiskRules {

  static final int REVIEW_AT = 50;
  static final int BLOCK_AT = 80;
  private static final int MAX_SCORE = 100;
  private static final long HIGH_VALUE_KRW = 300_000L;
  private static final long NEW_ACCOUNT_DAYS = 7L;

  private RiskRules() {}

  static RiskResult score(RiskFacts f) {
    List<String> signals = new ArrayList<>();
    int points =
        velocity(f, signals)
            + deviceReuse(f, signals)
            + ipReuse(f, signals)
            + newAccountHighValue(f, signals)
            + geoMismatch(f, signals)
            + couponAbuse(f, signals);
    int score = Math.min(points, MAX_SCORE);
    return new RiskResult(score, actionFor(score), List.copyOf(signals));
  }

  static FraudAction actionFor(int score) {
    if (score >= BLOCK_AT) {
      return FraudAction.BLOCK;
    }
    return score >= REVIEW_AT ? FraudAction.REVIEW : FraudAction.ALLOW;
  }

  private static int velocity(RiskFacts f, List<String> out) {
    if (f.ordersLastHour() >= 5) {
      out.add("VELOCITY_HIGH");
      return 30;
    }
    if (f.ordersLastHour() >= 3) {
      out.add("VELOCITY_ELEVATED");
      return 15;
    }
    return 0;
  }

  private static int deviceReuse(RiskFacts f, List<String> out) {
    if (f.deviceBuyers() >= 3) {
      out.add("DEVICE_REUSE_HIGH");
      return 25;
    }
    if (f.deviceBuyers() >= 2) {
      out.add("DEVICE_REUSE_ELEVATED");
      return 10;
    }
    return 0;
  }

  private static int ipReuse(RiskFacts f, List<String> out) {
    if (f.ipBuyers() >= 5) {
      out.add("IP_REUSE_HIGH");
      return 15;
    }
    return 0;
  }

  private static int newAccountHighValue(RiskFacts f, List<String> out) {
    if (f.accountAgeDays() < NEW_ACCOUNT_DAYS && f.orderTotalKrw() >= HIGH_VALUE_KRW) {
      out.add("NEW_ACCOUNT_HIGH_VALUE");
      return 30;
    }
    return 0;
  }

  private static int geoMismatch(RiskFacts f, List<String> out) {
    if (f.geoMismatch()) {
      out.add("GEO_MISMATCH");
      return 20;
    }
    return 0;
  }

  private static int couponAbuse(RiskFacts f, List<String> out) {
    if (f.couponUses30d() >= 3) {
      out.add("COUPON_ABUSE");
      return 25;
    }
    return 0;
  }
}
