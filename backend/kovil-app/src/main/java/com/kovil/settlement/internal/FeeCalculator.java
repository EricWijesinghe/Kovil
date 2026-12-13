package com.kovil.settlement.internal;

import java.util.List;

/**
 * Pure fee arithmetic in basis points, rounding down in KRW (plan 2.9): payout = sale amount - sale
 * amount x commission rate (category) - sale amount x payment fee rate (method).
 */
final class FeeCalculator {

  static final long BP_DENOMINATOR = 10_000L;

  /** Part of a sale amount charged at one commission rate. */
  record CommissionBase(long baseKrw, int rateBp) {}

  private FeeCalculator() {}

  static FeeSplit split(long grossKrw, FeePolicy policy) {
    return split(List.of(new CommissionBase(grossKrw, policy.rateBp())), policy.pgPassThroughBp());
  }

  /**
   * Commission floored per rate bucket; the payment fee floored once on the whole sale amount,
   * since the PG charges the payment, not its categories.
   */
  static FeeSplit split(List<CommissionBase> bases, int pgFeeBp) {
    if (bases.isEmpty()) {
      throw new IllegalArgumentException("no commission base");
    }
    long gross = 0L;
    long commission = 0L;
    for (CommissionBase base : bases) {
      if (base.baseKrw() < 0) {
        throw new IllegalArgumentException("negative commission base");
      }
      gross = Math.addExact(gross, base.baseKrw());
      commission += Math.multiplyExact(base.baseKrw(), base.rateBp()) / BP_DENOMINATOR;
    }
    long pgFee = Math.multiplyExact(gross, pgFeeBp) / BP_DENOMINATOR;
    return new FeeSplit(gross, commission, pgFee, gross - commission - pgFee);
  }
}
