package com.kovil.order.internal;

import static com.kovil.order.internal.OrderState.PREPARING;
import static com.kovil.order.internal.OrderState.SHIPPED;

import com.kovil.address.api.CourierAddressPort;
import com.kovil.address.api.CourierAddressPort.CourierAddress;
import com.kovil.order.api.OrderDtos.BulkShipmentResult;
import com.kovil.order.api.OrderDtos.BulkShipmentRow;
import com.kovil.order.api.OrderDtos.SellerOrder;
import com.kovil.order.api.OrderDtos.ShipmentRequest;
import com.kovil.order.api.OrderEvents.OrderShipped;
import com.kovil.order.api.WaybillLookup;
import com.kovil.order.internal.OrderRows.LabelRow;
import com.kovil.order.internal.OrderRows.SellerOrderRow;
import com.kovil.shared.web.ApiException;
import com.kovil.shared.web.CursorPage;
import com.kovil.shared.web.ErrorCode;
import com.kovil.shared.web.Limit;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

/** Seller fulfilment: own order groups only. Order-level status follows the groups. */
@Service
public class SellerOrderService {

  static final int MAX_TRACKING_LENGTH = 64;
  static final int MAX_LABEL_ROWS = 1000;
  static final int MAX_BULK_ROWS = 500;

  private final OrderRepository repo;
  private final OrderViews views;
  private final ApplicationEventPublisher events;
  private final OrderService orders;
  private final CourierAddressPort addresses;
  private final WaybillLookup waybills;
  private final TransactionTemplate rowTx;

  SellerOrderService(
      OrderRepository repo,
      OrderViews views,
      ApplicationEventPublisher events,
      OrderService orders,
      CourierAddressPort addresses,
      WaybillLookup waybills,
      TransactionTemplate rowTx) {
    this.repo = repo;
    this.views = views;
    this.events = events;
    this.orders = orders;
    this.addresses = addresses;
    this.waybills = waybills;
    this.rowTx = rowTx;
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
    String carrier = requireText(request == null ? null : request.carrierCode(), "carrierCode");
    String tracking = requireText(request == null ? null : request.trackingNo(), "trackingNo");
    SellerOrderRow group = lock(sellerId, id);
    verifyWaybill(carrier, tracking);
    group.status().moveTo(SHIPPED);
    CombinedPacking.require(
        repo.packingKey(id).orElseThrow(OrderService::notFound),
        repo.trackingOwners(carrier, tracking, id));
    repo.setShipment(id, carrier, tracking);
    syncOrder(group.orderId());
    long buyerId = repo.findOrder(group.orderId()).orElseThrow(OrderService::notFound).buyerId();
    events.publishEvent(new OrderShipped(group.orderId(), id, carrier, tracking, buyerId));
    return views.sellerView(reload(sellerId, id));
  }

  /**
   * Saves each row in its own transaction and reports per row, so one bad waybill does not roll
   * back the others. Not transactional itself: the per-row transactions must commit independently.
   */
  public List<BulkShipmentResult> markShippedBulk(long sellerId, List<BulkShipmentRow> rows) {
    if (rows == null || rows.isEmpty() || rows.size() > MAX_BULK_ROWS) {
      throw new ApiException(
          HttpStatus.UNPROCESSABLE_CONTENT,
          ErrorCode.VALIDATION_FAILED,
          "rows must contain 1 to " + MAX_BULK_ROWS + " entries");
    }
    List<BulkShipmentResult> results = new ArrayList<>(rows.size());
    for (int i = 0; i < rows.size(); i++) {
      results.add(shipOneRow(sellerId, i, rows.get(i)));
    }
    return results;
  }

  private BulkShipmentResult shipOneRow(long sellerId, int index, BulkShipmentRow row) {
    if (row == null || row.orderId() == null) {
      return BulkShipmentResult.failed(
          index, null, ErrorCode.VALIDATION_FAILED, "orderId required");
    }
    ShipmentRequest request = new ShipmentRequest(row.carrierCode(), row.trackingNo());
    try {
      rowTx.executeWithoutResult(s -> markShipped(sellerId, row.orderId(), request));
      return BulkShipmentResult.saved(index, row.orderId());
    } catch (ApiException e) {
      return BulkShipmentResult.failed(index, row.orderId(), e.code(), e.getMessage());
    }
  }

  /** Carrier lookup must succeed before a waybill is saved; a lookup outage refuses the save. */
  private void verifyWaybill(String carrier, String tracking) {
    switch (waybills.verify(carrier, tracking)) {
      case OK -> {}
      case UNKNOWN_CARRIER ->
          throw new ApiException(
              HttpStatus.UNPROCESSABLE_CONTENT, ErrorCode.VALIDATION_FAILED, "carrierCode unknown");
      case LOOKUP_FAILED ->
          throw new ApiException(
              HttpStatus.SERVICE_UNAVAILABLE,
              ErrorCode.SERVICE_UNAVAILABLE,
              "Carrier tracking lookup failed; the waybill was not saved");
    }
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
