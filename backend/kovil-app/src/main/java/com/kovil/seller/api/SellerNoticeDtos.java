package com.kovil.seller.api;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/** Seller-facing 공지 read model: upcoming fee changes and the caller's own warning history. */
public final class SellerNoticeDtos {

  private SellerNoticeDtos() {}

  /**
   * A fee policy that takes effect in the future. {@code categoryId} is null for the platform-wide
   * default. Rates are basis points (300 = 3%).
   */
  public record FeeChangeNotice(
      Long categoryId, int rateBp, int pgPassThroughBp, Instant effectiveFrom) {}

  /** One WARN sanction against the caller. {@code status} is ACTIVE or LIFTED. */
  public record WarningItem(UUID id, String reason, String status, Instant createdAt) {}

  /**
   * {@code warningCount} is cumulative. {@code exposureBlockThreshold} is the count at which new
   * product exposure is restricted (14 days), so the screen never hardcodes it.
   */
  public record SellerNotices(
      List<FeeChangeNotice> feeChanges,
      List<WarningItem> warnings,
      long warningCount,
      int exposureBlockThreshold) {}
}
