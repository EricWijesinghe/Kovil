package com.kovil.settlement.api;

import java.time.Instant;
import java.util.UUID;

/**
 * Settlement-side events. P3 order and refund publishers that lack these records must publish them
 * (or a bridge must). A refund may be partial: amountKrw is at most the line's unrefunded gross,
 * and repeated refunds for one seller order are reversed pro rata (H4).
 */
public final class SettlementInbound {

  private SettlementInbound() {}

  public record OrderConfirmed(UUID sellerOrderId, Instant confirmedAt) {}

  public record OrderDelivered(UUID sellerOrderId, Instant deliveredAt) {}

  /**
   * amountKrw is the gross of the returned lines. recoveryKrw is the coupon discount the buyer
   * keeps (ADR-MRP-1 rev.1), sellerRecoveryKrw the seller-funded part of it. Cash back = amount -
   * recovery.
   */
  /**
   * An open seller line cancelled with the order: gross reversed, recovery kept (ADR-MRP-1 rev.1).
   */
  public record SellerOrderCancelled(
      UUID sellerOrderId, long grossKrw, long recoveryKrw, long sellerRecoveryKrw) {}

  public record SellerOrderRefunded(
      UUID refundId, UUID sellerOrderId, long amountKrw, long recoveryKrw, long sellerRecoveryKrw) {

    public SellerOrderRefunded(UUID refundId, UUID sellerOrderId, long amountKrw) {
      this(refundId, sellerOrderId, amountKrw, 0L, 0L);
    }
  }

  /**
   * A price-protection credit paid in points: platform marketing expense against points liability.
   */
  public record MarketingExpense(UUID sourceId, long amountKrw) {}

  /** Reverses a MarketingExpense whose claim was taken back by a return or cancel. */
  public record MarketingExpenseReversed(UUID sourceId, long amountKrw) {}
}
