package com.kovil.order.api;

import com.kovil.payment.api.RefundAccountBody;
import com.kovil.payment.api.TossCheckoutParams;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

/** Wire shapes for /v1/orders, /v1/seller/orders, /v1/admin/orders. KRW as whole-number longs. */
public final class OrderDtos {

  private OrderDtos() {}

  /**
   * One line of a buy-now order: a purchasable SKU by public id and a quantity. The server prices
   * it from the catalog; no client price is accepted.
   */
  public record BuyNowLine(UUID skuId, int qty) {}

  /**
   * points is whole KRW of loyalty points to spend; null or 0 spends none. A non-empty items list
   * is buy-now mode: those lines are checked out and the server cart is left untouched.
   */
  public record CheckoutRequest(
      UUID addressId,
      List<UUID> couponIds,
      Long points,
      DeliveryNote deliveryNote,
      List<BuyNowLine> items) {
    public CheckoutRequest(UUID addressId) {
      this(addressId, List.of(), 0L, null, List.of());
    }

    public CheckoutRequest(UUID addressId, List<UUID> couponIds, Long points) {
      this(addressId, couponIds, points, null, List.of());
    }

    public CheckoutRequest(
        UUID addressId, List<UUID> couponIds, Long points, DeliveryNote deliveryNote) {
      this(addressId, couponIds, points, deliveryNote, List.of());
    }
  }

  /**
   * Delivery memo as the buyer picked it: English chip codes (LEAVE_AT_DOOR, ...) and the building
   * entrance code. The server renders it to Korean for the courier.
   */
  public record DeliveryNote(List<String> memoCodes, String entranceCode) {}

  /**
   * Quote request. Null couponIds auto-selects the largest-discount combination; an explicit list
   * (possibly empty) is used as sent. Null or 0 points spends none.
   */
  public record CheckoutPreviewRequest(List<UUID> couponIds, Long points, List<BuyNowLine> items) {
    public CheckoutPreviewRequest(List<UUID> couponIds, Long points) {
      this(couponIds, points, List.of());
    }
  }

  /**
   * Quote: shippingKrw is the sum of each seller's fee; totalKrw is after coupons, shipping and
   * points; couponIds are the ones it was computed with.
   */
  public record CheckoutPreview(
      long itemsKrw,
      long discountKrw,
      long shippingKrw,
      long totalKrw,
      long pointsKrw,
      List<UUID> couponIds) {}

  /** toss is the Toss SDK requestPayment params; the client pays with them, the server confirms. */
  public record CheckoutOrder(
      UUID orderId,
      String status,
      long amountKrw,
      String orderName,
      Instant expiresAt,
      TossCheckoutParams toss) {}

  /** An unpaid order the buyer can pay now; expiresAt is when its stock hold lapses. */
  public record ResumableCheckout(UUID orderId, long totalKrw, Instant expiresAt) {}

  public record OrderItem(
      UUID id,
      UUID skuId,
      UUID productId,
      String productTitle,
      String size,
      String color,
      int qty,
      long unitPriceKrw,
      long lineTotalKrw,
      String status,
      Shipment shipment) {}

  public record Shipment(
      String carrierCode, String trackingNo, Instant shippedAt, Instant deliveredAt) {}

  /** shipDueAt is the dispatch deadline while the group still awaits its tracking number. */
  public record SellerOrder(
      UUID id,
      String status,
      long subtotalKrw,
      List<OrderItem> items,
      Shipment shipment,
      Instant shipDueAt) {}

  /**
   * Seller order list row (S-19 PC table): {@link SellerOrder} plus the buyer order number, payment
   * time and method. Here shipDueAt follows the seller's own 발송 기한 store setting. paymentMethod is
   * the PG method name (null before payment or when the PG did not report one).
   */
  public record SellerOrderListItem(
      UUID id,
      String status,
      long subtotalKrw,
      List<OrderItem> items,
      Shipment shipment,
      Instant shipDueAt,
      String orderNo,
      Instant paidAt,
      String paymentMethod) {}

  /** Tab badges of the seller order list; cancelRequests are pending buyer cancel requests. */
  public record SellerOrderCounts(
      long paid, long preparing, long shipped, long delivered, long cancelRequests) {}

  public record Order(
      UUID id,
      String orderNo,
      String status,
      long itemsKrw,
      long discountKrw,
      long shippingKrw,
      long totalKrw,
      Instant createdAt,
      Instant paidAt,
      List<SellerOrder> sellers,
      String cancelReason,
      Instant cancelledAt,
      String refundApprovalNo) {}

  public record OrderSummary(
      UUID id, String orderNo, String status, long totalKrw, Instant createdAt) {}

  public record OrderCancelRequest(String reasonCode, RefundAccountBody refundAccount) {}

  public record ShipmentRequest(String carrierCode, String trackingNo) {}

  /** Sold-out reason picked by the seller; must be one of SoldOutReasons. */
  public record SoldOutRequest(String reasonCode) {}

  public record AdminOrderItem(
      UUID id,
      String orderNo,
      String status,
      long totalKrw,
      UUID buyerId,
      int sellerCount,
      Instant createdAt) {}

  /** A-17 order detail for staff: totals, seller groups with shipment, and payment receipts. */
  public record AdminOrderDetail(
      UUID id,
      String orderNo,
      String status,
      long itemsKrw,
      long discountKrw,
      long shippingKrw,
      long totalKrw,
      UUID buyerId,
      Instant createdAt,
      Instant paidAt,
      List<AdminSellerOrderItem> sellers,
      List<com.kovil.payment.api.PaymentReceipt> payments,
      List<StatusMoment> history) {}

  /** One status moment of an order, from the order and seller-order timestamps. */
  public record StatusMoment(String status, Instant at) {}

  /**
   * One seller group for staff. commissionRateBp and pgFeeRateBp are the take rates snapshotted on
   * the settlement line (basis points); null until the settlement line exists.
   */
  public record AdminSellerOrderItem(
      UUID id,
      long sellerId,
      String status,
      String carrierCode,
      String trackingNo,
      Instant shippedAt,
      Integer commissionRateBp,
      Integer pgFeeRateBp) {}

  /** One invoice-monitor row: a seller order matching one anomaly category. */
  public record TrackingAnomalyItem(
      UUID sellerOrderId,
      String orderNo,
      long sellerId,
      /** Seller profile public id: the key for the seller detail and its phone reveal. */
      UUID sellerPublicId,
      String status,
      String trackingNo,
      TrackingAnomalyType type,
      Instant since) {}

  /** Buyer cancel request awaiting the seller's approve or reject. */
  /** shipped: the seller already shipped, so the request can be rejected (S-24), not approved. */
  public record CancelRequest(
      UUID id, UUID orderId, String reasonCode, Instant requestedAt, boolean shipped) {}

  /** Rejecting a shipped order's cancel request needs the tracking number on record (S-24). */
  public record CancelRejectRequest(String trackingNo) {}
}
