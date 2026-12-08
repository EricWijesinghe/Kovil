package com.kovil.loyalty.api;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import java.time.Instant;
import java.util.UUID;

/** Customer-facing points views. Points are KRW-denominated; no internal ids leak. */
public final class LoyaltyDtos {

  private LoyaltyDtos() {}

  public record BalanceView(
      long balance, String tier, int earnRateBp, long maxSpendBp, boolean checkedInToday) {}

  public record HistoryItem(UUID id, String kind, long points, Instant createdAt) {}

  public record CheckinView(String date, long pointsEarned, long balance) {}

  /** Staff view of the points policy. Values come from kovil.loyalty.points configuration. */
  public record PolicyView(
      long minUsePoints,
      long reviewTextPoints,
      long reviewPhotoPoints,
      int reviewMinChars,
      long ootdPoints,
      long commentPoints,
      int commentDailyMax,
      int reclaimWindowDays,
      int expiryMonths) {}

  /**
   * Lifetime totals in points. Issued = earns; used = checkout spends; lost = expiry and reclaims.
   */
  public record PointsSummary(long issued, long used, long expired, long reclaimed) {}

  /** Staff grant or reclaim. Requires a reason for the audit trail; points are positive. */
  public record AdjustRequest(@Positive long points, @NotBlank @Size(max = 200) String reason) {}

  public record AdjustResult(long balance, boolean applied) {}
}
