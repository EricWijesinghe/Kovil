package com.kovil.order.api;

import com.kovil.payment.api.RefundAccountBody;
import com.kovil.payment.api.TossCheckoutParams;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

/** Wire shapes for /v1/orders, /v1/seller/orders, /v1/admin/orders. KRW as whole-number longs. */
public final class OrderDtos {

  private OrderDtos() {}

  /** points is whole KRW of loyalty points to spend; null or 0 spends none. */
  public record CheckoutRequest(UUID addressId, List<UUID> couponIds, Long points) {
    public CheckoutRequest(UUID addressId) {
      this(addressId, List.of(), 0L);
    }
  }

  /**
   * Quote request. Null couponIds auto-selects the largest-discount combination; an explicit list
   * (possibly empty) is used as sent. Null or 0 points spends none.
   */
  public record CheckoutPreviewRequest(List<UUID> couponIds, Long points) {}

  /** Quote: totalKrw is after coupons and points; couponIds are the ones it was computed with. */
  public record CheckoutPreview(
      long itemsKrw, long discountKrw, long totalKrw, long pointsKrw, List<UUID> couponIds) {}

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
      long lineTotalKrw) {}

  public record Shipment(String carrierCode, String trackingNo, Instant shippedAt) {}

  public record SellerOrder(
      UUID id, String status, long subtotalKrw, List<OrderItem> items, Shipment shipment) {}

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
      String cancelReason) {}

  public record OrderSummary(
      UUID id, String orderNo, String status, long totalKrw, Instant createdAt) {}

  public record OrderCancelRequest(String reasonCode, RefundAccountBody refundAccount) {}

  public record ShipmentRequest(String carrierCode, String trackingNo) {}

  /** S-23: a seller's sold-out reason; {@code reasonCode} is one of the SoldOutReason names. */
  public record SoldOutRequest(@NotBlank @Size(max = 40) String reasonCode) {}

  /** S-23 notice: sold-out cancels over the window, the share of orders and the warning line. */
  public record SoldOutRate(
      long soldOutCancels, long orders, BigDecimal percent, int warningPercent, int windowDays) {}

  /** S-24: buyer asks to cancel one seller group after preparation starts. */
  public record CancelRequestCreate(
      @NotNull UUID sellerOrderId, @NotBlank @Size(max = 40) String reasonCode) {}

  /** S-24: a pending, approved or rejected buyer cancel request with its seller group. */
  public record CancelRequestView(
      UUID id, String status, String reasonCode, Instant createdAt, SellerOrder order) {}

  /** S-24 reject: proof of shipment is required, the group must already be shipped. */
  public record CancelRejectRequest(
      @NotBlank @Size(max = 40) String carrierCode, @NotBlank @Size(max = 64) String trackingNo) {}

  public record AdminOrderItem(
      UUID id,
      String orderNo,
      String status,
      long totalKrw,
      UUID buyerId,
      int sellerCount,
      Instant createdAt) {}

  /** One invoice-monitor row: a seller order matching one anomaly category. */
  public record TrackingAnomalyItem(
      UUID sellerOrderId,
      String orderNo,
      long sellerId,
      String status,
      String trackingNo,
      TrackingAnomalyType type,
      Instant since) {}
}
