package com.kovil.loyalty.api;

import java.time.Instant;
import java.util.UUID;

/** Customer-facing points views. Points are KRW-denominated; no internal ids leak. */
public final class LoyaltyDtos {

  private LoyaltyDtos() {}

  /**
   * expiringSoonPoints and nextExpiryAt cover open lots ending within the notice window; null when
   * none.
   */
  public record BalanceView(
      long balance,
      String tier,
      int earnRateBp,
      long maxSpendBp,
      boolean checkedInToday,
      long expiringSoonPoints,
      Instant nextExpiryAt) {}

  public record HistoryItem(UUID id, String kind, long points, Instant createdAt) {}

  public record CheckinView(String date, long pointsEarned, long balance) {}
}
