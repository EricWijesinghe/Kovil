package com.kovil.recs.api;

import java.math.BigDecimal;

/**
 * Feed ranking knobs (A-24). Weights are w1 preference, w2 season, w3 newest, w4 popularity and must
 * sum to exactly 1.000. Ratios use 0..1 values.
 */
public final class RecoSettingsDtos {

  private RecoSettingsDtos() {}

  public record Settings(
      BigDecimal wPreference,
      BigDecimal wSeason,
      BigDecimal wNewest,
      BigDecimal wPopularity,
      BigDecimal exploreRatio,
      int newProductDays,
      int sameSellerConsecutive,
      BigDecimal popularityCapPct) {}
}
