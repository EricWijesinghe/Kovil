package com.kovil.loyalty.api;

import com.kovil.loyalty.api.LoyaltyDtos.HistoryItem;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

/** Staff views of the points programme. Members appear by public id only. */
public final class LoyaltyAdminDtos {

  private LoyaltyAdminDtos() {}

  /** The admin Points menu policy (spec 2.14). Amounts in points (KRW-denominated). */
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

  public record Totals(long issued, long used, long expired, long reclaimed, long adminGranted) {}

  public record Adjustment(
      UUID id, String direction, long points, String reason, Instant createdAt) {}

  public record MemberPoints(
      UUID memberId,
      long balance,
      String tier,
      List<HistoryItem> history,
      List<Adjustment> adjustments) {}

  public record AdjustmentRequest(
      @NotNull @Positive Long points, @NotBlank @Size(max = 200) String reason) {}
}
