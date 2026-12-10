package com.kovil.loyalty.api;

import java.time.Instant;
import java.util.UUID;

/** Customer-facing points views. Points are KRW-denominated; no internal ids leak. */
public final class LoyaltyDtos {

  private LoyaltyDtos() {}

  /** expiringWithin30Days: open points whose lot lapses in the next 30 days (C-68). */
  public record BalanceView(
      long balance,
      String tier,
      int earnRateBp,
      long maxSpendBp,
      boolean checkedInToday,
      long expiringWithin30Days) {}

  public record HistoryItem(UUID id, String kind, long points, Instant createdAt) {}

  /** Earn amounts and reclaim window the app shows next to community actions (C-64, C-66). */
  public record PointsPolicy(long ootdPoints, long commentPoints, int reclaimWindowDays) {}

  public record CheckinView(String date, long pointsEarned, long balance) {}
}
