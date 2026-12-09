package com.kovil.seller.api;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

/** Seller-facing notices, warning history and the admin commission notice request. */
public final class SellerNoticeDtos {

  private SellerNoticeDtos() {}

  public record NoticeView(
      UUID id, String kind, BigDecimal ratePercent, Instant effectiveAt, Instant createdAt) {}

  public record PenaltyEntry(String kind, Instant createdAt, Instant expiresAt) {}

  /**
   * Warning status for the seller: {@code warningsSinceBlock} of {@code warningLimit} before a
   * 14-day new-product exposure block; {@code exposureBlockedUntil} set while the block runs.
   */
  public record PenaltyStatus(
      int warningsSinceBlock,
      int warningLimit,
      Instant exposureBlockedUntil,
      List<PenaltyEntry> history) {}

  public record CommissionNoticeRequest(
      @NotNull @DecimalMin("0") @DecimalMax("100") BigDecimal ratePercent,
      @NotNull Instant effectiveAt) {}
}
