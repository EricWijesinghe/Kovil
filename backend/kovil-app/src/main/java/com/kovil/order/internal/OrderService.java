package com.kovil.order.internal;

import static com.kovil.order.internal.OrderState.CANCELLED;
import static com.kovil.order.internal.OrderState.PENDING_PAYMENT;
import static com.kovil.order.internal.OrderState.PREPARING;

import com.kovil.inventory.api.InventoryApi;
import com.kovil.order.api.OrderDtos.AdminOrderDetail;
import com.kovil.order.api.OrderDtos.AdminOrderItem;
import com.kovil.order.api.OrderDtos.AdminSellerOrderItem;
import com.kovil.order.api.OrderDtos.CancelRequest;
import com.kovil.order.api.OrderDtos.Order;
import com.kovil.order.api.OrderDtos.OrderSummary;
import com.kovil.order.api.OrderDtos.StatusMoment;
import com.kovil.order.api.OrderEvents.OrderCancelled;
import com.kovil.order.internal.OrderRepository.CancelRequestRow;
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
import java.util.Map;
import java.util.UUID;
import java.util.regex.Pattern;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Buyer reads and cancellation, staff listing, and the hold-expiry transition. */
@Service
public class OrderService {

  static final Pattern ORDER_NO_PATTERN = Pattern.compile("[A-Za-z0-9-]{4,40}");
  static final Pattern TRACKING_PATTERN = Pattern.compile("[A-Za-z0-9 -]{4,40}");

  static final String DEFAULT_REASON = "BUYER_CANCELLED";
  static final String TIMEOUT_REASON = "PAYMENT_TIMEOUT";
  static final String SOLD_OUT_REASON = "SELLER_SOLD_OUT";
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
  public CursorPage<OrderSummary> list(long buyerId, String cursor, Integer limit, String status) {
    int size = Limit.clamp(limit);
    OrderListFilter filter = OrderListFilter.parse(status);
    List<OrderRow> rows = repo.buyerOrders(buyerId, OrderViews.afterId(cursor), size + 1, filter);
    Map<UUID, OrderRepository.ListPreview> previews =
        repo.listPreviews(rows.stream().map(OrderRow::id).toList());
    return CursorPage.of(
        rows.stream().map(o -> views.summary(o, previews.get(o.id()))).toList(),
        size,
        s -> s.id().toString());
  }

  @Transactional(readOnly = true)
  public CursorPage<AdminOrderItem> listForStaff(
      String status,
      String orderNo,
      String trackingNo,
      Long sellerId,
      UUID buyerPublicId,
      String cursor,
      Integer limit) {
    String no = blankToNull(orderNo);
    String tracking = blankToNull(trackingNo);
    requireSearchTerm(no, ORDER_NO_PATTERN, "orderNo must be 4-40 letters, digits or hyphens");
    requireSearchTerm(
        tracking, TRACKING_PATTERN, "trackingNo must be 4-40 letters, digits, spaces or hyphens");
    int size = Limit.clamp(limit);
    List<AdminOrderItem> rows =
        repo.adminPage(
            blankToNull(status),
            no,
            tracking,
            sellerId,
            buyerPublicId,
            OrderViews.afterId(cursor),
            size + 1);
    return CursorPage.of(rows, size, a -> a.id().toString());
  }

  private static Integer rateOrNull(OrderRepository.FeeRates rates, boolean commission) {
    if (rates == null) {
      return null;
    }
    return commission ? rates.commissionRateBp() : rates.pgFeeRateBp();
  }

  /** A-17 detail panel: totals, seller groups with shipment, and payment receipts. */
  @Transactional(readOnly = true)
  public AdminOrderDetail adminDetail(UUID orderId) {
    OrderRow order =
        repo.findOrder(orderId)
            .orElseThrow(
                () -> new ApiException(HttpStatus.NOT_FOUND, ErrorCode.NOT_FOUND, "Not found"));
    Map<UUID, OrderRepository.FeeRates> rates = repo.settlementRates(orderId);
    List<AdminSellerOrderItem> sellers =
        repo.sellerOrders(orderId).stream()
            .map(
                s ->
                    new AdminSellerOrderItem(
                        s.id(),
                        s.sellerId(),
                        s.status().name(),
                        s.carrierCode(),
                        s.trackingNo(),
                        s.shippedAt(),
                        rateOrNull(rates.get(s.id()), true),
                        rateOrNull(rates.get(s.id()), false)))
            .toList();
    return new AdminOrderDetail(
        order.id(),
        order.orderNo(),
        order.status().name(),
        order.itemsKrw(),
        order.discountKrw(),
        order.shippingKrw(),
        order.totalKrw(),
        repo.buyerPublicId(orderId),
        order.createdAt(),
        order.paidAt(),
        sellers,
        payments.receiptsForStaff(orderId),
        repo.historyRows(orderId).stream().map(h -> new StatusMoment(h.status(), h.at())).toList());
  }

  /** Blank search terms are ignored; a present term must match the pattern (no broad scans). */
  private static void requireSearchTerm(String term, Pattern pattern, String message) {
    if (term != null && !pattern.matcher(term).matches()) {
      throw new ApiException(
          HttpStatus.UNPROCESSABLE_CONTENT, ErrorCode.VALIDATION_FAILED, message);
    }
  }

  /** Buyer cancel: allowed only while no seller group has shipped. */
  @Transactional
  public Order cancel(long buyerId, UUID orderId, String reasonCode) {
    return cancel(buyerId, orderId, reasonCode, null);
  }

  /**
   * Buyer cancel. Before seller confirm (PAID) it refunds at once. After confirm (PREPARING) it
   * only files a request the seller approves or rejects. The refund account a paid virtual-account
   * order needs is checked before any state changes, so a missing one rejects the whole cancel.
   */
  @Transactional
  public Order cancel(long buyerId, UUID orderId, String reasonCode, RefundAccount refundAccount) {
    OrderRow order = lockedOwnedBy(buyerId, orderId);
    requireBeforeShipment(order);
    if (order.status() == PREPARING) {
      requestCancel(order, reasonOrDefault(reasonCode));
      return views.detail(repo.findOrder(orderId).orElseThrow());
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

  private void requestCancel(OrderRow order, String reason) {
    // shortcut: post-confirm cancel for virtual-account orders needs a refund account at request
    // time
    if (payments.refundAccountRequired(order.id())) {
      throw new ApiException(
          HttpStatus.UNPROCESSABLE_CONTENT,
          ErrorCode.VALIDATION_FAILED,
          "Cancel after seller confirm is unavailable for virtual-account payments");
    }
    if (repo.hasPendingCancelRequest(order.id())) {
      throw new ApiException(
          HttpStatus.CONFLICT, ErrorCode.ORDER_STATE_CONFLICT, "Cancel already requested");
    }
    repo.insertCancelRequest(UUID.randomUUID(), order.id(), order.buyerId(), reason);
  }

  /** Seller approves a buyer's cancel request: full refund, the same path as sold-out. */
  @Transactional
  public void approveCancelRequest(long sellerId, UUID requestId) {
    CancelRequestRow request = pendingRequest(sellerId, requestId);
    OrderRow order = repo.lockOrder(request.orderId()).orElseThrow(OrderService::notFound);
    requireBeforeShipment(order);
    // shortcut: multi-seller cancel request needs per-group decisions, upgrade then
    if (repo.sellerOrders(order.id()).size() != 1) {
      throw new ApiException(
          HttpStatus.CONFLICT,
          ErrorCode.ORDER_STATE_CONFLICT,
          "Cancel requests support single-seller orders only");
    }
    cancelOrder(order, request.reasonCode());
    repo.decideCancelRequest(request.id(), "APPROVED");
  }

  /**
   * Spec S-24: a cancel request can be rejected only after the seller shipped, and only by typing
   * the tracking number on record (the buyer then goes the return route). Before shipment the
   * seller can only approve.
   */
  @Transactional
  public void rejectCancelRequest(long sellerId, UUID requestId, String trackingNo) {
    CancelRequestRow request = pendingRequest(sellerId, requestId);
    List<String> shipped = repo.sellerTrackingNos(request.orderId(), sellerId);
    if (shipped.isEmpty()) {
      throw new ApiException(
          HttpStatus.CONFLICT,
          ErrorCode.ORDER_STATE_CONFLICT,
          "A cancel request can only be rejected after shipment; approve it instead");
    }
    String typed = trackingNo == null ? "" : trackingNo.trim();
    if (shipped.stream().noneMatch(t -> t.equalsIgnoreCase(typed))) {
      throw new ApiException(
          HttpStatus.UNPROCESSABLE_CONTENT,
          ErrorCode.VALIDATION_FAILED,
          "trackingNo must match the tracking number on record");
    }
    repo.decideCancelRequest(request.id(), "REJECTED");
  }

  @Transactional(readOnly = true)
  public List<CancelRequest> pendingCancelRequests(long sellerId) {
    return repo.pendingCancelRequests(sellerId).stream()
        .map(
            r ->
                new CancelRequest(
                    r.id(), r.orderId(), r.reasonCode(), r.requestedAt(), r.shipped()))
        .toList();
  }

  private CancelRequestRow pendingRequest(long sellerId, UUID requestId) {
    return repo.lockPendingCancelRequest(requestId, sellerId).orElseThrow(OrderService::notFound);
  }

  private void requireBeforeShipment(OrderRow order) {
    boolean shipped =
        repo.sellerOrders(order.id()).stream().anyMatch(s -> !s.status().beforeShipment());
    if (!order.status().beforeShipment() || shipped) {
      throw new ApiException(
          HttpStatus.CONFLICT, ErrorCode.ORDER_STATE_CONFLICT, "Order has already shipped");
    }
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
    promo.extendForSoldOut(orderId); // before release: the restored coupon must still be live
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
