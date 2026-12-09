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

  /** One per paid order: each seller's group with its lead product and dispatch deadline. */
  public record SellerOrdersPaid(UUID orderId, String orderNo, List<SellerGroupPaid> groups) {}

  /** A seller's share of a paid order, as shown in the new-order notice. */
  public record SellerGroupPaid(
      long sellerId, String productTitle, String option, Instant shipDeadlineAt) {}

  /** A still-unshipped seller group whose dispatch deadline is near (reminder push). */
  public record SellerShipDeadlineNear(
      long sellerId,
      UUID sellerOrderId,
      String orderNo,
      String productTitle,
      Instant shipDeadlineAt) {}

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
}
