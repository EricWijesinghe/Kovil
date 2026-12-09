package com.kovil.order.internal;

import static com.kovil.order.internal.OrderState.PREPARING;
import static com.kovil.order.internal.OrderState.SHIPPED;

import com.kovil.address.api.CourierAddressPort;
import com.kovil.address.api.CourierAddressPort.CourierAddress;
import com.kovil.order.api.OrderDtos.SellerOrder;
import com.kovil.order.api.OrderDtos.ShipmentRequest;
import com.kovil.order.api.OrderEvents.OrderShipped;
import com.kovil.order.api.SoldOutReason;
import com.kovil.order.internal.OrderRows.CancelRequestRow;
import com.kovil.order.internal.OrderRows.LabelRow;
import com.kovil.order.internal.OrderRows.SellerOrderRow;
import com.kovil.shared.web.ApiException;
import com.kovil.shared.web.CursorPage;
import com.kovil.shared.web.ErrorCode;
import com.kovil.shared.web.Limit;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Seller fulfilment: own order groups only. Order-level status follows the groups. */
@Service
public class SellerOrderService {

  static final int MAX_TRACKING_LENGTH = 64;
  static final int MAX_LABEL_ROWS = 1000;

  private final OrderRepository repo;
  private final OrderViews views;
  private final ApplicationEventPublisher events;
  private final OrderService orders;
  private final CourierAddressPort addresses;

  SellerOrderService(
      OrderRepository repo,
      OrderViews views,
      ApplicationEventPublisher events,
      OrderService orders,
      CourierAddressPort addresses) {
    this.repo = repo;
    this.views = views;
    this.events = events;
    this.orders = orders;
    this.addresses = addresses;
  }

  @Transactional(readOnly = true)
  public CursorPage<SellerOrder> list(long sellerId, String cursor, Integer limit) {
    int size = Limit.clamp(limit);
    List<SellerOrderRow> rows =
        repo.sellerOrderPage(sellerId, OrderViews.afterId(cursor), size + 1);
    return CursorPage.of(
        rows.stream().map(views::sellerView).toList(), size, s -> s.id().toString());
  }

  @Transactional
  public SellerOrder markPreparing(long sellerId, UUID id) {
    SellerOrderRow group = lock(sellerId, id);
    repo.updateSellerOrderStatus(id, group.status().moveTo(PREPARING));
    syncOrder(group.orderId());
    return views.sellerView(reload(sellerId, id));
  }

  /** Sold out: the shared cancel path refunds in full and restores coupon and points. */
  @Transactional
  public SellerOrder markSoldOut(long sellerId, UUID id, SoldOutReason reason) {
    SellerOrderRow group = lock(sellerId, id);
    orders.cancelSoldOut(group.orderId(), reason);
    return views.sellerView(reload(sellerId, id));
  }

  /** Approve a buyer cancel request: refunds the whole order through the shared cancel path. */
  @Transactional
  public SellerOrder approveCancelRequest(long sellerId, UUID id) {
    SellerOrderRow group = lock(sellerId, id);
    CancelRequestRow request = pendingRequest(id);
    orders.approveCancelRequest(group.orderId(), id, request.reasonCode());
    return views.sellerView(reload(sellerId, id));
  }

  /**
   * Reject a buyer cancel request: the parcel has already left, so the seller records the tracking
   * number (required) and the order moves to SHIPPED. The request closes in the same transaction.
   */
  @Transactional
  public SellerOrder rejectCancelRequest(long sellerId, UUID id, ShipmentRequest request) {
    pendingRequest(lock(sellerId, id).id());
    return markShipped(sellerId, id, request);
  }

  private CancelRequestRow pendingRequest(UUID sellerOrderId) {
    return repo.pendingCancelRequest(sellerOrderId)
        .orElseThrow(
            () ->
                new ApiException(
                    HttpStatus.CONFLICT,
                    ErrorCode.ORDER_STATE_CONFLICT,
                    "No pending cancel request on this order"));
  }

  @Transactional
  public SellerOrder markShipped(long sellerId, UUID id, ShipmentRequest request) {
    String carrier = requireText(request == null ? null : request.carrierCode(), "carrierCode");
    String tracking = requireText(request == null ? null : request.trackingNo(), "trackingNo");
    SellerOrderRow group = lock(sellerId, id);
    group.status().moveTo(SHIPPED);
    CombinedPacking.require(
        repo.packingKey(id).orElseThrow(OrderService::notFound),
        repo.trackingOwners(carrier, tracking, id));
    repo.setShipment(id, carrier, tracking);
    // Shipping while a buyer cancel request is open is the rejection of that request.
    repo.resolveCancelRequest(id, "REJECTED");
    syncOrder(group.orderId());
    long buyerId = repo.findOrder(group.orderId()).orElseThrow(OrderService::notFound).buyerId();
    events.publishEvent(new OrderShipped(group.orderId(), id, carrier, tracking, buyerId));
    return views.sellerView(reload(sellerId, id));
  }

  /** Courier bulk-upload CSV for seller groups still to ship, one row per waybill. */
  @Transactional(readOnly = true)
  public String shippingLabelsCsv(long sellerId) {
    List<CourierAddress> labels =
        repo.labelRows(sellerId, MAX_LABEL_ROWS).stream().map(this::label).toList();
    return ShippingLabelCsv.render(labels);
  }

  private CourierAddress label(LabelRow row) {
    return addresses.courierAddress(row.buyerId(), row.addressId());
  }

  /** Takes back a mistaken tracking entry; allowed only inside the 30-minute undo window. */
  @Transactional
  public SellerOrder undoShipment(long sellerId, UUID id, Instant now) {
    SellerOrderRow group = lock(sellerId, id);
    if (group.status() != SHIPPED || !ShipmentUndoWindow.isOpen(group.shippedAt(), now)) {
      throw new ApiException(
          HttpStatus.CONFLICT,
          ErrorCode.ORDER_STATE_CONFLICT,
          "Shipment can only be undone within 30 minutes of marking it shipped");
    }
    repo.clearShipment(id);
    syncOrder(group.orderId());
    return views.sellerView(reload(sellerId, id));
  }

  private SellerOrderRow lock(long sellerId, UUID id) {
    return repo.lockSellerOrder(id, sellerId).orElseThrow(OrderService::notFound);
  }

  private SellerOrderRow reload(long sellerId, UUID id) {
    return repo.lockSellerOrder(id, sellerId).orElseThrow(OrderService::notFound);
  }

  /** The order's aggregate state is the earliest state among its seller groups. */
  private void syncOrder(UUID orderId) {
    List<OrderState> states =
        repo.sellerOrders(orderId).stream().map(SellerOrderRow::status).toList();
    repo.updateOrderStatus(orderId, OrderState.aggregate(states), null);
  }

  private static String requireText(String value, String field) {
    if (value == null || value.isBlank() || value.length() > MAX_TRACKING_LENGTH) {
      throw new ApiException(
          HttpStatus.UNPROCESSABLE_CONTENT,
          ErrorCode.VALIDATION_FAILED,
          field + " is required (max " + MAX_TRACKING_LENGTH + " characters)");
    }
    return value.trim();
  }
}
