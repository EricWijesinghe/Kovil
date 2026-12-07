package com.kovil.settlement.api;

import java.time.Instant;
import java.util.UUID;

/**
 * Settlement-side events. P3 order and refund publishers that lack these records must publish them
 * (or a bridge must). Refund amount must equal the seller order gross (partial refunds: P5).
 */
public final class SettlementInbound {

  private SettlementInbound() {}

  public record OrderConfirmed(UUID sellerOrderId, Instant confirmedAt) {}

  public record OrderDelivered(UUID sellerOrderId, Instant deliveredAt) {}

  public record SellerOrderRefunded(UUID refundId, UUID sellerOrderId, long amountKrw) {}
}
