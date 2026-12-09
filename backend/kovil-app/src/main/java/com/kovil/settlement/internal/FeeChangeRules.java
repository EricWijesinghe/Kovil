package com.kovil.settlement.internal;

import com.kovil.shared.error.ProblemException;
import java.time.Duration;
import java.time.Instant;
import org.springframework.http.HttpStatus;

/** Fee rate change rules: cuts apply now, increases only after a notice window (ADR-032). */
final class FeeChangeRules {

  static final Duration INCREASE_NOTICE = Duration.ofDays(30);
  static final String NO_RATE_CHANGE = "NO_RATE_CHANGE";
  static final String INCREASE_NOTICE_TOO_SHORT = "INCREASE_NOTICE_TOO_SHORT";
  static final String RATE_CHANGE_PENDING = "RATE_CHANGE_PENDING";

  private FeeChangeRules() {}

  /** Returns when the new rate takes effect; throws a problem for an invalid change. */
  static Instant effectiveFor(int currentBp, int nextBp, Instant requested, Instant now) {
    if (nextBp == currentBp) {
      throw ProblemException.conflict(NO_RATE_CHANGE, "rate is already " + currentBp + " bp");
    }
    if (nextBp < currentBp) {
      return now;
    }
    if (requested == null || requested.isBefore(now.plus(INCREASE_NOTICE))) {
      throw new ProblemException(
          HttpStatus.BAD_REQUEST,
          INCREASE_NOTICE_TOO_SHORT,
          "increases take effect at least 30 days after notice");
    }
    return requested;
  }
}
