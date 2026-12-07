package com.kovil.loyalty.internal;

/** Membership tier from trailing 6-month paid spend. Earn rate is basis points of the order. */
enum Tier {
  BRONZE(100, 0L),
  SILVER(150, 500_000L),
  GOLD(200, 2_000_000L);

  private final int earnRateBp;
  private final long minSpendKrw;

  Tier(int earnRateBp, long minSpendKrw) {
    this.earnRateBp = earnRateBp;
    this.minSpendKrw = minSpendKrw;
  }

  int earnRateBp() {
    return earnRateBp;
  }

  long earnFor(long orderTotalKrw) {
    return orderTotalKrw * earnRateBp / LoyaltyPolicy.BASIS_POINTS;
  }

  /** Highest tier whose threshold the spend reaches; values are declared in ascending order. */
  static Tier forSpend(long spendKrw) {
    Tier result = BRONZE;
    for (Tier tier : values()) {
      if (spendKrw >= tier.minSpendKrw) {
        result = tier;
      }
    }
    return result;
  }

  static Tier named(String name) {
    return valueOf(name);
  }
}
