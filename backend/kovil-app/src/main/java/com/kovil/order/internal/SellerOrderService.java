package com.kovil.order.internal;

import static com.kovil.order.internal.OrderState.PREPARING;
import static com.kovil.order.internal.OrderState.SHIPPED;

import com.kovil.address.api.CourierAddressPort;
import com.kovil.address.api.CourierAddressPort.CourierAddress;
import com.kovil.order.api.OrderDtos.SellerOrder;
import com.kovil.order.api.OrderDtos.ShipmentRequest;
import com.kovil.order.api.OrderDtos.SoldOutRate;
import com.kovil.order.api.OrderEvents.OrderShipped;
import com.kovil.order.internal.OrderRows.LabelRow;
import com.kovil.order.internal.OrderRows.SellerOrderRow;
import com.kovil.shared.id.Ids;
import com.kovil.shared.web.ApiException;
import com.kovil.shared.web.CursorPage;
import com.kovil.shared.web.ErrorCode;
import com.kovil.shared.web.Limit;
import java.time.Duration;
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
  private final SoldOutRepository soldOut;

  SellerOrderService(
      OrderRepository repo,
      OrderViews views,
      ApplicationEventPublisher events,
      OrderService orders,
      CourierAddressPort addresses,
      SoldOutRepository soldOut) {
    this.repo = repo;
    this.views = views;
    this.events = events;
    this.orders = orders;
    this.addresses = addresses;
    this.soldOut = soldOut;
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

  /**
   * Sold out (S-23): the shared cancel path refunds in full and restores coupon and points. The
   * reason is recorded only after that cancel succeeds, so the rate never counts a failed attempt.
   */
  @Transactional
  public SellerOrder markSoldOut(long sellerId, UUID id, String reasonCode) {
    SoldOutReason reason = SoldOutReason.parse(reasonCode);
    SellerOrderRow group = lock(sellerId, id);
    orders.cancelSoldOut(group.orderId());
    soldOut.insert(Ids.newUuidV7(), id, sellerId, reason);
    return views.sellerView(reload(sellerId, id));
  }

  /** S-23 notice: sold-out cancels as a share of this seller's orders over the last 30 days. */
  @Transactional(readOnly = true)
  public SoldOutRate soldOutRate(long sellerId, Instant now) {
    Instant since = now.minus(Duration.ofDays(SoldOutRates.WINDOW_DAYS));
    return SoldOutRates.of(
        soldOut.countSoldOut(sellerId, since), soldOut.countOrders(sellerId, since));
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
