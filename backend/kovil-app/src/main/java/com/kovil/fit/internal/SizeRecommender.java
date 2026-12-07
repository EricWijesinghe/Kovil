package com.kovil.fit.internal;

import java.util.List;

/**
 * Rule-based size pick. Base is the caller's usual size when the chart has it, else the chart
 * midpoint once similar buyers are enough. Majority "small" votes move one size up, majority
 * "large" one size down. The confidence is the share of similar buyers who said TRUE_TO_SIZE.
 */
final class SizeRecommender {

  /** Below this many similar buyers the buyer signal is ignored. */
  static final int MIN_SAMPLE = 5;

  private SizeRecommender() {}

  /** Fit votes from similar buyers. Counts are of reviews with a fit value. */
  record FitCounts(long total, long trueToSize, long small, long large) {
    static final FitCounts NONE = new FitCounts(0, 0, 0, 0);
  }

  /** size and confidencePercent are null when there is no usable signal. */
  record Result(String size, Integer confidencePercent, int sampleSize, String basis) {}

  static Result recommend(List<String> sizes, String usualSize, FitCounts counts) {
    int sample = (int) counts.total();
    boolean enough = counts.total() >= MIN_SAMPLE;
    if (sizes.isEmpty()) {
      return new Result(null, null, sample, "NO_DATA");
    }
    String basis;
    int index;
    if (usualSize != null && sizes.contains(usualSize)) {
      index = sizes.indexOf(usualSize);
      basis = "USUAL_SIZE";
    } else if (enough) {
      index = sizes.size() / 2;
      basis = "CHART_MIDPOINT";
    } else {
      return new Result(null, null, sample, "NO_DATA");
    }
    if (!enough) {
      return new Result(sizes.get(index), null, sample, basis);
    }
    int shifted = clamp(index + shift(counts), sizes.size());
    int confidence = (int) (counts.trueToSize() * 100 / counts.total());
    return new Result(sizes.get(shifted), confidence, sample, basis);
  }

  private static int shift(FitCounts counts) {
    if (counts.small() * 2 > counts.total()) {
      return 1;
    }
    return counts.large() * 2 > counts.total() ? -1 : 0;
  }

  private static int clamp(int index, int size) {
    return Math.max(0, Math.min(size - 1, index));
  }
}
