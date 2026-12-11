package com.kovil.benefits.internal;

/** Pure arithmetic for the benefits summary. */
final class BenefitsMath {

  static final long PER_UNIT_CHARS = 1_000L;

  private BenefitsMath() {}

  /** Whole KRW for the characters sent, at the price per 1,000 characters (rounded down). */
  static long translationCostKrw(long chars, long unitPricePer1k) {
    return chars * unitPricePer1k / PER_UNIT_CHARS;
  }

  /** Commission is stored as a credit (negative) on the fee revenue account. */
  static long commissionFromLedger(long signedSumKrw) {
    return -signedSumKrw;
  }
}
