package com.kovil.order.internal;

import com.kovil.order.api.OrderDtos.CancelRejectRequest;
import com.kovil.order.api.OrderDtos.CancelRequestCreate;
import com.kovil.order.api.OrderDtos.CancelRequestView;
import com.kovil.order.internal.CancelRequestRepository.CancelRequestRow;
import com.kovil.order.internal.OrderRows.SellerOrderRow;
import com.kovil.shared.id.Ids;
import com.kovil.shared.web.ApiException;
import com.kovil.shared.web.ErrorCode;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Buyer cancel requests after preparation starts (S-24). The buyer opens one per seller group; the
 * seller approves (full refund) or rejects (only once shipped, with the tracking number as proof).
 */
@Service
public class CancelRequestService {

  static final int LIST_LIMIT = 50;

  private final CancelRequestRepository requests;
  private final OrderRepository repo;
  private final OrderViews views;
  private final OrderService orders;

  CancelRequestService(
      CancelRequestRepository requests,
      OrderRepository repo,
      OrderViews views,
      OrderService orders) {
    this.requests = requests;
    this.repo = repo;
    this.views = views;
    this.orders = orders;
  }

  /**
   * Buyer side: only while the seller group is PREPARING, the state where instant cancel is closed.
   */
  @Transactional
  public CancelRequestView create(long buyerId, UUID orderId, CancelRequestCreate request) {
    repo.lockOrder(orderId)
        .filter(order -> order.buyerId() == buyerId)
        .orElseThrow(OrderService::notFound);
    SellerOrderRow group = group(orderId, request.sellerOrderId());
    if (group.status() != OrderState.PREPARING) {
      throw conflict("Cancel requests are only accepted after preparation starts");
    }
    if (requests.hasOpenFor(group.id())) {
      throw conflict("A cancel request is already open for this seller order");
    }
    UUID id = Ids.newUuidV7();
    String reason = OrderService.reasonOrDefault(request.reasonCode());
    requests.insert(id, orderId, group.id(), group.sellerId(), reason);
    CancelRequestRow row =
        new CancelRequestRow(
            id,
            orderId,
            group.id(),
            group.sellerId(),
            reason,
            CancelRequestRepository.PENDING,
            Instant.now());
    return viewOf(row);
  }

  @Transactional(readOnly = true)
  public List<CancelRequestView> pendingForSeller(long sellerId) {
    return requests.pendingForSeller(sellerId, LIST_LIMIT).stream().map(this::viewOf).toList();
  }

  /** Approve: refunds the whole order through the shared cancel path, while nothing has shipped. */
  @Transactional
  public CancelRequestView approve(long sellerId, UUID requestId) {
    CancelRequestRow row = openRequest(sellerId, requestId);
    if (!group(row.orderId(), row.sellerOrderId()).status().beforeShipment()) {
      throw conflict("Order has already shipped");
    }
    orders.cancelApprovedRequest(row.orderId());
    requests.decide(requestId, CancelRequestRepository.APPROVED, null, null);
    return viewOf(decided(sellerId, requestId));
  }

  /** Reject: allowed only once the group has shipped; the carrier and tracking number are kept. */
  @Transactional
  public CancelRequestView reject(long sellerId, UUID requestId, CancelRejectRequest request) {
    CancelRequestRow row = openRequest(sellerId, requestId);
    if (group(row.orderId(), row.sellerOrderId()).status().beforeShipment()) {
      throw conflict("A cancel request can only be rejected after the order has shipped");
    }
    requests.decide(
        requestId,
        CancelRequestRepository.REJECTED,
        request.carrierCode().trim(),
        request.trackingNo().trim());
    return viewOf(decided(sellerId, requestId));
  }

  private CancelRequestRow openRequest(long sellerId, UUID requestId) {
    CancelRequestRow row = decided(sellerId, requestId);
    if (!CancelRequestRepository.PENDING.equals(row.status())) {
      throw conflict("Cancel request is already decided");
    }
    return row;
  }

  private CancelRequestRow decided(long sellerId, UUID requestId) {
    return requests.lockForSeller(requestId, sellerId).orElseThrow(OrderService::notFound);
  }

  private SellerOrderRow group(UUID orderId, UUID sellerOrderId) {
    return repo.sellerOrders(orderId).stream()
        .filter(g -> g.id().equals(sellerOrderId))
        .findFirst()
        .orElseThrow(OrderService::notFound);
  }

  private CancelRequestView viewOf(CancelRequestRow row) {
    return new CancelRequestView(
        row.id(),
        row.status(),
        row.reasonCode(),
        row.createdAt(),
        views.sellerView(group(row.orderId(), row.sellerOrderId())));
  }

  private static ApiException conflict(String message) {
    return new ApiException(HttpStatus.CONFLICT, ErrorCode.ORDER_STATE_CONFLICT, message);
  }
}
