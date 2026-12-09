package com.kovil.order.internal;

import static com.kovil.order.internal.OrderState.PREPARING;
import static com.kovil.order.internal.OrderState.SHIPPED;

import com.kovil.address.api.CourierAddressPort;
import com.kovil.address.api.CourierAddressPort.CourierAddress;
import com.kovil.order.api.OrderDtos.CancelRequest;
import com.kovil.order.api.OrderDtos.SellerOrder;
import com.kovil.order.api.OrderDtos.ShipmentRequest;
import com.kovil.order.api.OrderEvents.OrderShipped;
import com.kovil.order.api.TrackingNumberCheck;
import com.kovil.order.api.TrackingNumberCheck.TrackingLookup;
import com.kovil.order.internal.OrderRows.LabelRow;
import com.kovil.order.internal.OrderRows.SellerOrderRow;
import com.kovil.shared.web.ApiException;
import com.kovil.shared.web.CursorPage;
import com.kovil.shared.web.ErrorCode;
import com.kovil.shared.web.Limit;
import java.time.Instant;
import java.util.List;
import java.util.Locale;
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
  private final TrackingNumberCheck tracking;

  SellerOrderService(
      OrderRepository repo,
      OrderViews views,
      ApplicationEventPublisher events,
      OrderService orders,
      CourierAddressPort addresses,
      TrackingNumberCheck tracking) {
    this.repo = repo;
    this.views = views;
    this.events = events;
    this.orders = orders;
    this.addresses = addresses;
    this.tracking = tracking;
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
  public SellerOrder markSoldOut(long sellerId, UUID id) {
    SellerOrderRow group = lock(sellerId, id);
    orders.cancelSoldOut(group.orderId());
    return views.sellerView(reload(sellerId, id));
  }

  @Transactional
  public SellerOrder markShipped(long sellerId, UUID id, ShipmentRequest request) {
    String carrier =
        requireText(request == null ? null : request.carrierCode(), "carrierCode")
            .toUpperCase(java.util.Locale.ROOT);
    String trackingNo = requireText(request == null ? null : request.trackingNo(), "trackingNo");
    requireKnownTracking(carrier, trackingNo);
    SellerOrderRow group = lock(sellerId, id);
    group.status().moveTo(SHIPPED);
    CombinedPacking.require(
        repo.packingKey(id).orElseThrow(OrderService::notFound),
        repo.trackingOwners(carrier, trackingNo, id));
    repo.setShipment(id, carrier, trackingNo);
    syncOrder(group.orderId());
    long buyerId = repo.findOrder(group.orderId()).orElseThrow(OrderService::notFound).buyerId();
    events.publishEvent(new OrderShipped(group.orderId(), id, carrier, trackingNo, buyerId));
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

  /** Refuses a waybill the carrier does not know, or when the carrier lookup itself fails. */
  private void requireKnownTracking(String carrier, String trackingNo) {
    TrackingLookup lookup = tracking.lookup(carrier, trackingNo);
    switch (lookup) {
      case FOUND -> {}
      case UNSUPPORTED_CARRIER ->
          throw new ApiException(
              HttpStatus.UNPROCESSABLE_CONTENT,
              ErrorCode.VALIDATION_FAILED,
              "carrierCode is not a supported courier");
      case NOT_FOUND ->
          throw new ApiException(
              HttpStatus.UNPROCESSABLE_CONTENT,
              ErrorCode.VALIDATION_FAILED,
              "Tracking number not found in the carrier's tracking");
      case UNAVAILABLE ->
          throw new ApiException(
              HttpStatus.SERVICE_UNAVAILABLE,
              ErrorCode.SERVICE_UNAVAILABLE,
              "Carrier tracking is unavailable, try again later");
    }
  }

  private SellerOrderRow lock(long sellerId, UUID id) {
    return repo.lockSellerOrder(id, sellerId).orElseThrow(OrderService::notFound);
  }

  private SellerOrderRow reload(long sellerId, UUID id) {
    return repo.lockSellerOrder(id, sellerId).orElseThrow(OrderService::notFound);
  }

  /** The order's aggregate state is the earliest state among its seller groups. */
  private void syncOrder(UUID orderId) {
    repo.syncAggregate(orderId);
  }

  @Transactional
  public void approveCancelRequest(long sellerId, UUID requestId) {
    orders.approveCancelRequest(sellerId, requestId);
  }

  @Transactional
  public void rejectCancelRequest(long sellerId, UUID requestId) {
    orders.rejectCancelRequest(sellerId, requestId);
  }

  @Transactional(readOnly = true)
  public List<CancelRequest> pendingCancelRequests(long sellerId) {
    return orders.pendingCancelRequests(sellerId);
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
