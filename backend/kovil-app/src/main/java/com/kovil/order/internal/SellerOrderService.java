package com.kovil.order.internal;

import static com.kovil.order.internal.OrderState.PREPARING;
import static com.kovil.order.internal.OrderState.SHIPPED;

import com.kovil.address.api.CourierAddressPort;
import com.kovil.address.api.CourierAddressPort.CourierAddress;
import com.kovil.order.api.OrderDtos.CancelRequest;
import com.kovil.order.api.OrderDtos.SellerOrder;
import com.kovil.order.api.OrderDtos.ShipmentRequest;
import com.kovil.order.api.OrderDtos.SoldOutRequest;
import com.kovil.order.api.OrderEvents.OrderShipped;
import com.kovil.order.internal.OrderRows.LabelRow;
import com.kovil.order.internal.OrderRows.LineStatus;
import com.kovil.order.internal.OrderRows.SellerOrderRow;
import com.kovil.seller.api.SellerSoldOutRecorder;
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
import org.springframework.transaction.support.TransactionTemplate;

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
  private final SellerSoldOutRecorder soldOutRecorder;
  private final ShipmentEntry entry;
  private final TransactionTemplate tx;

  SellerOrderService(
      OrderRepository repo,
      OrderViews views,
      ApplicationEventPublisher events,
      OrderService orders,
      CourierAddressPort addresses,
      SellerSoldOutRecorder soldOutRecorder,
      ShipmentEntry entry,
      TransactionTemplate tx) {
    this.repo = repo;
    this.views = views;
    this.events = events;
    this.orders = orders;
    this.addresses = addresses;
    this.soldOutRecorder = soldOutRecorder;
    this.entry = entry;
    this.tx = tx;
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
  public SellerOrder markSoldOut(long sellerId, UUID id, SoldOutRequest request) {
    String reason = SoldOutReasons.require(request == null ? null : request.reasonCode());
    SellerOrderRow group = lock(sellerId, id);
    orders.cancelSoldOut(group.orderId());
    soldOutRecorder.record(sellerId, id, reason);
    return views.sellerView(reload(sellerId, id));
  }

  /**
   * Whole group on one waybill: every line not already shipped alone takes it. The carrier lookup
   * runs before the transaction opens, so a slow vendor never holds a connection or a row lock.
   */
  public SellerOrder markShipped(long sellerId, UUID id, ShipmentRequest request) {
    String carrier = carrierOf(request);
    String tracking = trackingOf(request);
    entry.requireKnownWaybill(carrier, tracking);
    return tx.execute(status -> shipGroup(sellerId, id, carrier, tracking));
  }

  private SellerOrder shipGroup(long sellerId, UUID id, String carrier, String tracking) {
    SellerOrderRow group = lock(sellerId, id);
    group.status().moveTo(SHIPPED);
    checkPacking(id, carrier, tracking);
    repo.setShipment(id, carrier, tracking);
    syncOrder(group.orderId());
    publishShipped(group, carrier, tracking);
    return views.sellerView(reload(sellerId, id));
  }

  /**
   * One line on its own waybill. The group turns SHIPPED once every line has shipped; until then it
   * stays PREPARING. The carrier lookup runs before the transaction opens.
   */
  public SellerOrder markItemShipped(long sellerId, UUID id, UUID lineId, ShipmentRequest request) {
    String carrier = carrierOf(request);
    String tracking = trackingOf(request);
    entry.requireKnownWaybill(carrier, tracking);
    return tx.execute(status -> shipItem(sellerId, id, lineId, carrier, tracking));
  }

  private SellerOrder shipItem(
      long sellerId, UUID id, UUID lineId, String carrier, String tracking) {
    SellerOrderRow group = lock(sellerId, id);
    lineStatus(id, lineId).moveTo(SHIPPED);
    checkPacking(id, carrier, tracking);
    repo.setItemShipment(lineId, carrier, tracking);
    rollUpGroup(id, group.status());
    syncOrder(group.orderId());
    publishShipped(group, carrier, tracking);
    return views.sellerView(reload(sellerId, id));
  }

  private OrderState lineStatus(UUID groupId, UUID lineId) {
    return repo.groupLineStatuses(groupId).stream()
        .filter(l -> l.id().equals(lineId))
        .map(LineStatus::status)
        .findFirst()
        .orElseThrow(OrderService::notFound);
  }

  /** Group status is the earliest item state, the same rule the order applies to its groups. */
  private void rollUpGroup(UUID groupId, OrderState current) {
    List<OrderState> items =
        repo.groupLineStatuses(groupId).stream().map(LineStatus::status).toList();
    OrderState next = OrderState.aggregate(items);
    if (next != current) {
      repo.updateSellerOrderStatus(groupId, current.moveTo(next));
    }
  }

  private void checkPacking(UUID groupId, String carrier, String tracking) {
    CombinedPacking.require(
        repo.packingKey(groupId).orElseThrow(OrderService::notFound),
        repo.trackingOwners(carrier, tracking, groupId));
  }

  private void publishShipped(SellerOrderRow group, String carrier, String tracking) {
    long buyerId = repo.findOrder(group.orderId()).orElseThrow(OrderService::notFound).buyerId();
    events.publishEvent(new OrderShipped(group.orderId(), group.id(), carrier, tracking, buyerId));
  }

  /** Supported carrier's enum name, the value stored on the waybill and sent in OrderShipped. */
  private String carrierOf(ShipmentRequest request) {
    String raw = requireText(request == null ? null : request.carrierCode(), "carrierCode");
    return entry.carrier(raw);
  }

  private static String trackingOf(ShipmentRequest request) {
    return requireText(request == null ? null : request.trackingNo(), "trackingNo");
  }

  /** Courier bulk-upload CSV for seller groups still to ship, one row per waybill. */
  @Transactional(readOnly = true)
  public String shippingLabelsCsv(long sellerId) {
    List<ShippingLabelCsv.Line> labels =
        repo.labelRows(sellerId, MAX_LABEL_ROWS).stream().map(this::label).toList();
    return ShippingLabelCsv.render(labels);
  }

  private ShippingLabelCsv.Line label(LabelRow row) {
    CourierAddress address = addresses.courierAddress(row.buyerId(), row.addressId());
    return new ShippingLabelCsv.Line(address, row.deliveryMessage());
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
    if (group.trackingNo() == null) {
      throw new ApiException(
          HttpStatus.CONFLICT,
          ErrorCode.ORDER_STATE_CONFLICT,
          "Items shipped on their own waybills are not undone here");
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
    repo.syncAggregate(orderId);
  }

  @Transactional
  public void approveCancelRequest(long sellerId, UUID requestId) {
    orders.approveCancelRequest(sellerId, requestId);
  }

  @Transactional
  public void rejectCancelRequest(long sellerId, UUID requestId, String trackingNo) {
    orders.rejectCancelRequest(sellerId, requestId, trackingNo);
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
