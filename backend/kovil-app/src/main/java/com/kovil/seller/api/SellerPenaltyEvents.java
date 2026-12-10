package com.kovil.seller.api;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

/** Seller warnings and commission notices, published in the writing transaction. */
public final class SellerPenaltyEvents {

  private SellerPenaltyEvents() {}

  /**
   * A sold-out rate warning was recorded; {@code warningsSinceBlock} counts toward the 3-warning
   * block.
   */
  public record SellerWarningIssued(long sellerId, long warningsSinceBlock, Instant issuedAt) {}

  /** Commission change announced; sellers get it with the effective date at least 30 days out. */
  public record SellerCommissionNoticed(
      UUID noticeId, BigDecimal ratePercent, Instant effectiveAt, List<Long> sellerIds) {}
}
