package com.kovil.order.internal;

import java.time.Instant;
import java.util.UUID;

/** Persistence rows for the order module. Internal to the module. */
final class OrderRows {

  private OrderRows() {}

  record OrderRow(
      UUID id,
      String orderNo,
      long buyerId,
      OrderState status,
      long itemsKrw,
      long discountKrw,
      long shippingKrw,
      long totalKrw,
      Instant reservationExpiresAt,
      Instant createdAt,
      Instant paidAt) {}

  /** Who a seller group ships to; equal keys may share one waybill. */
  record PackingKey(long buyerId, UUID addressId) {}

  /** A seller group due for shipping, with the recipient needed for the courier label. */
  record LabelRow(UUID sellerOrderId, long buyerId, UUID addressId, String deliveryMessage) {}

  /** One status moment: the status name and when it happened. */
  record HistoryRow(String status, Instant at) {}

  record SellerOrderRow(
      UUID id,
      UUID orderId,
      long sellerId,
      OrderState status,
      long subtotalKrw,
      String carrierCode,
      String trackingNo,
      Instant shippedAt,
      Instant deliveredAt,
      String orderNo,
      Instant paidAt) {}

  /** An unshipped seller group, with its order number and paid time, for the dispatch reminder. */
  record DispatchDueRow(
      UUID sellerOrderId, long sellerId, String orderNo, String productTitle, Instant paidAt) {}

  record LineRow(
      UUID id,
      UUID sellerOrderId,
      UUID skuPublicId,
      UUID productId,
      String title,
      String size,
      String color,
      int qty,
      long unitPriceKrw,
      long lineTotalKrw,
      OrderState status,
      String carrierCode,
      String trackingNo,
      Instant shippedAt) {}

  /** A line's effective fulfilment state: its own once shipped alone, else its seller group's. */
  record LineStatus(UUID id, OrderState status) {}

  /** A line to insert at checkout; prices are already snapshotted. */
  record NewLine(
      UUID id,
      UUID orderId,
      UUID sellerOrderId,
      long skuId,
      UUID skuPublicId,
      String title,
      String size,
      String color,
      int qty,
      long unitPriceKrw,
      long lineTotalKrw) {}
}
