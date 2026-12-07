package com.kovil.settlement.internal;

/** Pure fee arithmetic in basis points, rounding down in KRW. */
final class FeeCalculator {

  static final long BP_DENOMINATOR = 10_000L;

  private FeeCalculator() {}

  static FeeSplit split(long grossKrw, FeePolicy policy) {
    long commission = Math.multiplyExact(grossKrw, policy.rateBp()) / BP_DENOMINATOR;
    long pgFee = Math.multiplyExact(grossKrw, policy.pgPassThroughBp()) / BP_DENOMINATOR;
    return new FeeSplit(grossKrw, commission, pgFee, grossKrw - commission - pgFee);
  }
}
