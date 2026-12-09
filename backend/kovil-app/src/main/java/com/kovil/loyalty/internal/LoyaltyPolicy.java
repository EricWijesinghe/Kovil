package com.kovil.loyalty.internal;

import java.time.ZoneId;

/** Loyalty rules. Points are KRW-denominated (1 point = ₩1); rates are basis points. */
final class LoyaltyPolicy {

  static final long BASIS_POINTS = 10_000L;

  /** Checkout cap: points may cover at most 50% of an order total. */
  static final long MAX_SPEND_BP = 5_000L;

  static final long CHECKIN_REWARD = 10L;
  static final int EXPIRY_MONTHS = 12;

  /** Lots expiring within this many days are shown as "expires soon" (C-68). */
  static final int EXPIRY_NOTICE_DAYS = 30;

  static final int TIER_WINDOW_MONTHS = 6;
  static final int EXPIRY_BATCH = 200;
  static final ZoneId CHECKIN_ZONE = ZoneId.of("Asia/Seoul");

  private LoyaltyPolicy() {}

  // Check-in is once per KST calendar day; the date doubles as the idempotency key.
  static String checkinDateKey(java.time.Instant now) {
    return now.atZone(CHECKIN_ZONE).toLocalDate().toString();
  }

  /** Start of the KST calendar day containing now; daily caps count from here. */
  static java.time.Instant kstDayStart(java.time.Instant now) {
    return now.atZone(CHECKIN_ZONE).toLocalDate().atStartOfDay(CHECKIN_ZONE).toInstant();
  }

  static long maxSpendFor(long orderTotalKrw) {
    return orderTotalKrw * MAX_SPEND_BP / BASIS_POINTS;
  }
}
