package com.kovil.settlement.internal;

import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;

/**
 * Payout limits. Constants are Assumptions from ADR-032 rev.1 and ADR-041; re-verify at P4 exit.
 */
final class PayoutPolicy {

  /** Above this a second factor is required at approval (ADR-032 A11). */
  static final long STEP_UP_THRESHOLD_KRW = 5_000_000L;

  /** Interim cap for sellers not yet fully approved, per calendar month (ADR-032 rev.1). */
  static final long INTERIM_CAP_KRW = 1_000_000L;

  /** New or changed account must age this long before approval (ADR-041). */
  static final Duration NEW_ACCOUNT_HOLD = Duration.ofHours(24);

  static final String FULLY_APPROVED = "APPROVED";

  private static final ZoneId SEOUL = ZoneId.of("Asia/Seoul");

  private PayoutPolicy() {}

  static boolean requiresStepUp(long amountKrw) {
    return amountKrw > STEP_UP_THRESHOLD_KRW;
  }

  /** Remaining monthly room. Unlimited (Long.MAX_VALUE) once the seller is fully approved. */
  static long remainingCap(String payoutStatus, long usedThisMonthKrw) {
    if (FULLY_APPROVED.equals(payoutStatus)) {
      return Long.MAX_VALUE;
    }
    return Math.max(0L, INTERIM_CAP_KRW - usedThisMonthKrw);
  }

  static boolean holdElapsed(Instant accountSetAt, Instant now) {
    return !now.isBefore(accountSetAt.plus(NEW_ACCOUNT_HOLD));
  }

  /** First instant of the Asia/Seoul calendar month containing {@code now}. */
  static Instant monthStart(Instant now) {
    return now.atZone(SEOUL).toLocalDate().withDayOfMonth(1).atStartOfDay(SEOUL).toInstant();
  }
}
