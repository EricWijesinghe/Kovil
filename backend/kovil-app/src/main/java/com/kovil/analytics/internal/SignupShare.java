package com.kovil.analytics.internal;

import com.kovil.analytics.api.AnalyticsDtos.NationalityShare;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;

/**
 * Share of declared-nationality sign-ups per nationality. Pure so the threshold rule is unit
 * tested.
 */
final class SignupShare {

  /** A nationality above this share of declared sign-ups gets a new display language. */
  static final double HIGHLIGHT_THRESHOLD = 0.10;

  private SignupShare() {}

  /**
   * Blank or null codes are unknown and excluded from both counts. Share is over declared sign-ups
   * only. Sorted by sign-ups, then code, so the order is stable.
   */
  static List<NationalityShare> compute(Map<String, Long> signupsByCode) {
    long total = 0;
    for (Map.Entry<String, Long> e : signupsByCode.entrySet()) {
      if (isKnown(e.getKey())) {
        total += e.getValue();
      }
    }
    List<NationalityShare> rows = new ArrayList<>();
    for (Map.Entry<String, Long> e : signupsByCode.entrySet()) {
      if (isKnown(e.getKey())) {
        double share = total == 0 ? 0.0 : (double) e.getValue() / total;
        rows.add(
            new NationalityShare(e.getKey(), e.getValue(), share, share > HIGHLIGHT_THRESHOLD));
      }
    }
    rows.sort(
        Comparator.comparingLong(NationalityShare::signups)
            .reversed()
            .thenComparing(NationalityShare::code));
    return rows;
  }

  static long totalDeclared(List<NationalityShare> rows) {
    return rows.stream().mapToLong(NationalityShare::signups).sum();
  }

  private static boolean isKnown(String code) {
    return code != null && !code.isBlank();
  }
}
