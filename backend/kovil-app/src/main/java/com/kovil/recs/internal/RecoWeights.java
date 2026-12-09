package com.kovil.recs.internal;

import com.kovil.shared.web.ApiException;
import com.kovil.shared.web.ErrorCode;
import org.springframework.http.HttpStatus;

/**
 * Home feed tuning (A-24): weights w1-w4 for preference, season, newest and popularity (sum must be
 * 1), one exploration tile every {@code exploreEvery} slots, and the new-product exposure window in
 * days. Immutable.
 */
public record RecoWeights(
    double preference,
    double season,
    double recency,
    double popularity,
    int exploreEvery,
    int newExposureDays) {

  static final double SUM_TOLERANCE = 0.001;
  static final int MIN_EXPLORE_EVERY = 2;
  static final int MAX_EXPLORE_EVERY = 20;
  static final int MIN_NEW_DAYS = 1;
  static final int MAX_NEW_DAYS = 30;

  /** Seeded defaults; match V10220__reco_weights.sql. */
  public static final RecoWeights DEFAULT = new RecoWeights(0.4, 0.2, 0.2, 0.2, 5, 7);

  /** Rejects out-of-range values and weights that do not sum to 1. Returns this when valid. */
  public RecoWeights validated() {
    for (double w : new double[] {preference, season, recency, popularity}) {
      if (!(w >= 0 && w <= 1)) throw invalid("each weight must be between 0 and 1");
    }
    if (Math.abs(preference + season + recency + popularity - 1) >= SUM_TOLERANCE) {
      throw invalid("weights must sum to 1");
    }
    if (exploreEvery < MIN_EXPLORE_EVERY || exploreEvery > MAX_EXPLORE_EVERY) {
      throw invalid("exploration tile ratio must be 1 in 2 to 1 in 20");
    }
    if (newExposureDays < MIN_NEW_DAYS || newExposureDays > MAX_NEW_DAYS) {
      throw invalid("new product exposure must be 1 to 30 days");
    }
    return this;
  }

  private static ApiException invalid(String message) {
    return new ApiException(HttpStatus.BAD_REQUEST, ErrorCode.VALIDATION_FAILED, message);
  }
}
