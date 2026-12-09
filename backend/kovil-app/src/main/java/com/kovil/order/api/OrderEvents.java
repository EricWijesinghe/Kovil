package com.kovil.order.api;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/** Domain events, published through Modulith's outbox in the same transaction as the change. */
public final class OrderEvents {

  private OrderEvents() {}

  public record OrderPlaced(
      UUID orderId, long buyerId, long totalKrw, Instant reservationExpiresAt) {}

  public record OrderPaid(UUID orderId, long buyerId, long totalKrw) {}

  /** One per paid order, listing each seller with a group in it (new-order push). */
  public record SellerOrdersPaid(UUID orderId, List<Long> sellerIds) {}

  /**
   * Checkout spend of loyalty points. Synchronous: a refused spend rolls the checkout back.
   * orderTotalKrw is the total before points, which caps the spend.
   */
  public record PointsSpendRequested(
      UUID orderId, long buyerId, long pointsKrw, long orderTotalKrw) {}

  /**
   * Pre-shipment cancel or payment timeout or payment failure. Payment refunds when it was paid.
   */
  public record OrderCancelled(UUID orderId, long buyerId, String reason) {}

  public record OrderShipped(
      UUID orderId, UUID sellerOrderId, String carrierCode, String trackingNo, long buyerId) {}

  /** A seller group still without tracking one day before its dispatch deadline. */
  public record SellerShipDeadlineWarning(UUID sellerOrderId, long sellerId, Instant dueAt) {}

  /** A seller group still without tracking past its dispatch deadline; the buyer is told. */
  public record SellerShipDeadlinePassed(
      UUID orderId, UUID sellerOrderId, long sellerId, long buyerId, Instant dueAt) {}
}
