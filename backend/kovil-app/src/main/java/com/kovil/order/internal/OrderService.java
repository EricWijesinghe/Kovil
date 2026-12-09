package com.kovil.order.internal;

import static com.kovil.order.internal.OrderState.CANCELLED;
import static com.kovil.order.internal.OrderState.PENDING_PAYMENT;
import static com.kovil.order.internal.OrderState.PREPARING;

import com.kovil.inventory.api.InventoryApi;
import com.kovil.order.api.OrderDtos.AdminOrderItem;
import com.kovil.order.api.OrderDtos.CancelRequestView;
import com.kovil.order.api.OrderDtos.Order;
import com.kovil.order.api.OrderDtos.OrderSummary;
import com.kovil.order.api.OrderEvents.OrderCancelled;
import com.kovil.order.internal.OrderRows.CancelRequestRow;
import com.kovil.order.internal.OrderRows.OrderRow;
import com.kovil.order.internal.OrderRows.SellerOrderRow;
import com.kovil.payment.api.PaymentApi;
import com.kovil.payment.api.RefundAccount;
import com.kovil.promo.api.PromoApi;
import com.kovil.shared.web.ApiException;
import com.kovil.shared.web.CursorPage;
import com.kovil.shared.web.ErrorCode;
import com.kovil.shared.web.Limit;
import com.kovil.timedeal.api.TimeDealApi;
import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.regex.Pattern;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Buyer reads and cancellation, staff listing, and the hold-expiry transition. */
@Service
public class OrderService {

  static final String DEFAULT_REASON = "BUYER_CANCELLED";
  static final String TIMEOUT_REASON = "PAYMENT_TIMEOUT";
  static final String SOLD_OUT_REASON = "SELLER_SOLD_OUT";
  static final String CANCEL_REQUEST_NONE = "NONE";
  private static final Pattern REASON_CODE = Pattern.compile("^[A-Z_]{1,40}$");

  private final OrderRepository repo;
  private final OrderViews views;
  private final InventoryApi inventory;
  private final ApplicationEventPublisher events;
  private final PromoApi promo;
  private final TimeDealApi timeDeals;
  private final PaymentApi payments;
  private final Clock clock;

  OrderService(
      OrderRepository repo,
      OrderViews views,
      InventoryApi inventory,
      ApplicationEventPublisher events,
      PromoApi promo,
      TimeDealApi timeDeals,
      PaymentApi payments,
      Clock clock) {
    this.repo = repo;
    this.views = views;
    this.inventory = inventory;
    this.events = events;
    this.promo = promo;
    this.timeDeals = timeDeals;
    this.payments = payments;
    this.clock = clock;
  }

  @Transactional(readOnly = true)
  public Order get(long buyerId, UUID orderId) {
    return views.detail(ownedBy(buyerId, orderId));
  }

  @Transactional(readOnly = true)
  public CursorPage<OrderSummary> list(long buyerId, String cursor, Integer limit) {
    int size = Limit.clamp(limit);
    List<OrderRow> rows = repo.buyerOrders(buyerId, OrderViews.afterId(cursor), size + 1);
    return CursorPage.of(rows.stream().map(views::summary).toList(), size, s -> s.id().toString());
  }

  @Transactional(readOnly = true)
  public CursorPage<AdminOrderItem> listForStaff(
      String status,
      String orderNo,
      String trackingNo,
      Long sellerId,
      String cursor,
      Integer limit) {
    int size = Limit.clamp(limit);
    List<AdminOrderItem> rows =
        repo.adminPage(
            blankToNull(status),
            blankToNull(orderNo),
            blankToNull(trackingNo),
            sellerId,
            OrderViews.afterId(cursor),
            size + 1);
    return CursorPage.of(rows, size, a -> a.id().toString());
  }

  /** Buyer cancel: allowed only while no seller group has shipped. */
  @Transactional
  public Order cancel(long buyerId, UUID orderId, String reasonCode) {
    return cancel(buyerId, orderId, reasonCode, null);
  }

  /**
   * Buyer cancel with the refund account a paid virtual-account order needs. The account is checked
   * before any state changes, so a missing one rejects the whole cancel.
   */
  @Transactional
  public Order cancel(long buyerId, UUID orderId, String reasonCode, RefundAccount refundAccount) {
    OrderRow order = lockedOwnedBy(buyerId, orderId);
    List<SellerOrderRow> groups = repo.sellerOrders(orderId);
    boolean shipped = groups.stream().anyMatch(s -> !s.status().beforeShipment());
    if (!order.status().beforeShipment() || shipped) {
      throw new ApiException(
          HttpStatus.CONFLICT, ErrorCode.ORDER_STATE_CONFLICT, "Order has already shipped");
    }
    // C-47: once the seller starts preparing, cancelling is a request the seller decides on.
    if (groups.stream().anyMatch(s -> s.status() == PREPARING)) {
      throw new ApiException(
          HttpStatus.CONFLICT,
          ErrorCode.ORDER_STATE_CONFLICT,
          "Order is being prepared. Send a cancel request instead.");
    }
    if (refundAccount == null && payments.refundAccountRequired(orderId)) {
      throw new ApiException(
          HttpStatus.UNPROCESSABLE_CONTENT,
          ErrorCode.VALIDATION_FAILED,
          "refundAccount is required to cancel a virtual-account payment");
    }
    cancelOrder(order, reasonOrDefault(reasonCode), refundAccount);
    return views.detail(repo.findOrder(orderId).orElseThrow());
  }

  /**
   * Buyer asks to cancel an order the seller is preparing (C-47). Nothing is refunded here; the
   * seller approves or rejects. shortcut: single-seller orders only, like sold-out, upgrade with
   * per-group decisions.
   */
  @Transactional
  public CancelRequestView requestCancel(long buyerId, UUID orderId, String reasonCode) {
    OrderRow order = lockedOwnedBy(buyerId, orderId);
    List<SellerOrderRow> groups = repo.sellerOrders(orderId);
    if (groups.size() != 1 || groups.get(0).status() != PREPARING || order.status() != PREPARING) {
      throw new ApiException(
          HttpStatus.CONFLICT,
          ErrorCode.ORDER_STATE_CONFLICT,
          "Cancel requests are only possible while the seller is preparing the order");
    }
    if (repo.lockOpenCancelRequest(orderId).isPresent()) {
      throw new ApiException(
          HttpStatus.CONFLICT, ErrorCode.ORDER_STATE_CONFLICT, "A cancel request is already open");
    }
    // Virtual-account refunds need a bank account the request does not capture; instant cancel
    // does.
    if (payments.refundAccountRequired(orderId)) {
      throw new ApiException(
          HttpStatus.UNPROCESSABLE_CONTENT,
          ErrorCode.VALIDATION_FAILED,
          "Cancel requests are not available for virtual-account payments");
    }
    repo.insertCancelRequest(UUID.randomUUID(), orderId, buyerId, reasonOrDefault(reasonCode));
    return cancelRequestView(orderId);
  }

  /** The buyer's latest cancel request for this order, or status NONE. */
  @Transactional(readOnly = true)
  public CancelRequestView cancelRequest(long buyerId, UUID orderId) {
    ownedBy(buyerId, orderId);
    return cancelRequestView(orderId);
  }

  /** Seller approves the open request: whole-order cancel with the normal refund path. */
  @Transactional
  public void approveCancelRequest(UUID orderId) {
    OrderRow order = repo.lockOrder(orderId).orElseThrow(OrderService::notFound);
    CancelRequestRow request = openCancelRequest(orderId);
    if (repo.sellerOrders(orderId).stream().anyMatch(s -> !s.status().beforeShipment())) {
      throw new ApiException(
          HttpStatus.CONFLICT, ErrorCode.ORDER_STATE_CONFLICT, "Order has already shipped");
    }
    cancelOrder(order, request.reasonCode());
    repo.resolveCancelRequest(request.id(), "APPROVED", "SELLER_APPROVED");
  }

  /** Seller declines the open request; the order stays in preparation. */
  @Transactional
  public void rejectCancelRequest(UUID orderId) {
    repo.lockOrder(orderId).orElseThrow(OrderService::notFound);
    CancelRequestRow request = openCancelRequest(orderId);
    repo.resolveCancelRequest(request.id(), "REJECTED", "SELLER_REJECTED");
  }

  private CancelRequestRow openCancelRequest(UUID orderId) {
    return repo.lockOpenCancelRequest(orderId)
        .orElseThrow(
            () ->
                new ApiException(
                    HttpStatus.CONFLICT,
                    ErrorCode.ORDER_STATE_CONFLICT,
                    "No open cancel request for this order"));
  }

  private CancelRequestView cancelRequestView(UUID orderId) {
    Optional<CancelRequestRow> latest = repo.latestCancelRequest(orderId);
    if (latest.isEmpty()) {
      return new CancelRequestView(CANCEL_REQUEST_NONE, null, null, null, null);
    }
    CancelRequestRow r = latest.get();
    return new CancelRequestView(
        r.status(), r.reasonCode(), r.requestedAt(), r.respondedAt(), r.responseReason());
  }

  /**
   * Seller sold-out: full refund now, coupon and points restored by the shared cancel path. Caller
   * holds the seller group's row lock.
   */
  @Transactional
  public void cancelSoldOut(UUID orderId) {
    OrderRow order = repo.lockOrder(orderId).orElseThrow(OrderService::notFound);
    List<SellerOrderRow> groups = repo.sellerOrders(orderId);
    // shortcut: whole-order cancel only, multi-seller needs per-group refundPartial, upgrade then
    if (groups.size() != 1) {
      throw new ApiException(
          HttpStatus.CONFLICT,
          ErrorCode.ORDER_STATE_CONFLICT,
          "Sold-out cancel supports single-seller orders only");
    }
    if (!order.status().beforeShipment() || !groups.get(0).status().beforeShipment()) {
      throw new ApiException(
          HttpStatus.CONFLICT, ErrorCode.ORDER_STATE_CONFLICT, "Order has already shipped");
    }
    // shortcut: no buyer refund account on sold-out, VA blocked, upgrade with account capture
    if (payments.refundAccountRequired(orderId)) {
      throw new ApiException(
          HttpStatus.UNPROCESSABLE_CONTENT,
          ErrorCode.VALIDATION_FAILED,
          "Sold-out cancel is unavailable for virtual-account payments");
    }
    cancelOrder(order, SOLD_OUT_REASON);
  }

  /** Hold TTL passed while still unpaid: cancel and release. No-op for any other state. */
  @Transactional
  public void expireIfPending(UUID orderId) {
    repo.lockOrder(orderId)
        .filter(o -> o.status() == PENDING_PAYMENT && !o.reservationExpiresAt().isAfter(now()))
        .ifPresent(o -> cancelOrder(o, TIMEOUT_REASON));
  }

  /** Shared by buyer cancel, timeout and payment failure. Caller holds the order row lock. */
  void cancelOrder(OrderRow order, String reason) {
    cancelOrder(order, reason, null);
  }

  private void cancelOrder(OrderRow order, String reason, RefundAccount refundAccount) {
    order.status().moveTo(CANCELLED);
    repo.updateOrderStatus(order.id(), CANCELLED, reason);
    for (SellerOrderRow group : repo.sellerOrders(order.id())) {
      repo.updateSellerOrderStatus(group.id(), CANCELLED);
    }
    inventory.release(order.id());
    promo.release(order.id());
    timeDeals.release(order.id());
    payments.cancelForOrder(order.id(), reason, refundAccount); // retry-safe
    events.publishEvent(new OrderCancelled(order.id(), order.buyerId(), reason));
  }

  Instant now() {
    return clock.instant();
  }

  private OrderRow ownedBy(long buyerId, UUID orderId) {
    return repo.findOrder(orderId)
        .filter(o -> o.buyerId() == buyerId)
        .orElseThrow(OrderService::notFound);
  }

  private OrderRow lockedOwnedBy(long buyerId, UUID orderId) {
    return repo.lockOrder(orderId)
        .filter(o -> o.buyerId() == buyerId)
        .orElseThrow(OrderService::notFound);
  }

  private static String reasonOrDefault(String reasonCode) {
    if (reasonCode == null || reasonCode.isBlank()) {
      return DEFAULT_REASON;
    }
    if (!REASON_CODE.matcher(reasonCode).matches()) {
      throw new ApiException(
          HttpStatus.UNPROCESSABLE_CONTENT, ErrorCode.VALIDATION_FAILED, "Invalid reasonCode");
    }
    return reasonCode;
  }

  static ApiException notFound() {
    return new ApiException(HttpStatus.NOT_FOUND, ErrorCode.NOT_FOUND, "Not found");
  }

  private static String blankToNull(String value) {
    return value == null || value.isBlank() ? null : value;
  }
}
