package com.kovil.order.api;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/** Wire shapes for /v1/orders, /v1/seller/orders, /v1/admin/orders. KRW as whole-number longs. */
public final class OrderDtos {

  private OrderDtos() {}

  public record CheckoutRequest(UUID addressId, List<UUID> couponIds) {
    public CheckoutRequest(UUID addressId) {
      this(addressId, List.of());
    }
  }

  public record CheckoutPreviewRequest(List<UUID> couponIds) {}

  public record CheckoutPreview(long itemsKrw, long discountKrw, long totalKrw) {}

  public record CheckoutOrder(
      UUID orderId, String status, long amountKrw, String orderName, Instant expiresAt) {}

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
      List<SellerOrder> sellers) {}

  public record OrderSummary(
      UUID id, String orderNo, String status, long totalKrw, Instant createdAt) {}

  public record OrderCancelRequest(String reasonCode) {}

  public record ShipmentRequest(String carrierCode, String trackingNo) {}

  public record AdminOrderItem(
      UUID id,
      String orderNo,
      String status,
      long totalKrw,
      UUID buyerId,
      int sellerCount,
      Instant createdAt) {}
}
