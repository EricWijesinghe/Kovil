package com.kovil.order.internal;

import static com.kovil.order.internal.OrderState.PREPARING;
import static com.kovil.order.internal.OrderState.SHIPPED;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.kovil.order.api.OrderDtos.CancelRejectRequest;
import com.kovil.order.api.OrderDtos.CancelRequestCreate;
import com.kovil.order.internal.CancelRequestRepository.CancelRequestRow;
import com.kovil.order.internal.OrderRows.OrderRow;
import com.kovil.order.internal.OrderRows.SellerOrderRow;
import com.kovil.shared.web.ApiException;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class CancelRequestServiceTest {

  private static final long BUYER = 7L;
  private static final long SELLER = 3L;

  private final UUID orderId = UUID.randomUUID();
  private final UUID groupId = UUID.randomUUID();
  private final UUID requestId = UUID.randomUUID();
  private final CancelRequestRepository requests = mock(CancelRequestRepository.class);
  private final OrderRepository repo = mock(OrderRepository.class);
  private final OrderService orders = mock(OrderService.class);
  private final CancelRequestService service =
      new CancelRequestService(requests, repo, mock(OrderViews.class), orders);

  @Test
  void buyerCanOpenRequestOnlyAfterPreparationStarts() {
    stubOrder(BUYER);
    stubGroup(PREPARING, null);
    when(requests.hasOpenFor(groupId)).thenReturn(false);

    var view = service.create(BUYER, orderId, new CancelRequestCreate(groupId, "CHANGED_MIND"));

    assertThat(view.status()).isEqualTo("PENDING");
    verify(requests).insert(any(), eq(orderId), eq(groupId), eq(SELLER), eq("CHANGED_MIND"));
  }

  @Test
  void requestBeforePreparationIsRejected() {
    stubOrder(BUYER);
    stubGroup(OrderState.PAID, null);

    assertThatThrownBy(
            () -> service.create(BUYER, orderId, new CancelRequestCreate(groupId, "CHANGED_MIND")))
        .isInstanceOf(ApiException.class);
    verify(requests, never()).insert(any(), any(), any(), anyLong(), anyString());
  }

  @Test
  void secondOpenRequestForSameGroupIsRejected() {
    stubOrder(BUYER);
    stubGroup(PREPARING, null);
    when(requests.hasOpenFor(groupId)).thenReturn(true);

    assertThatThrownBy(
            () -> service.create(BUYER, orderId, new CancelRequestCreate(groupId, "CHANGED_MIND")))
        .isInstanceOf(ApiException.class);
  }

  @Test
  void approveRefundsWholeOrderWhileUnshipped() {
    stubOpenRequest();
    stubGroup(PREPARING, null);

    service.approve(SELLER, requestId);

    verify(orders).cancelApprovedRequest(orderId);
    verify(requests).decide(requestId, CancelRequestRepository.APPROVED, null, null);
  }

  @Test
  void approveAfterShipmentIsRejected() {
    stubOpenRequest();
    stubGroup(SHIPPED, "CJ");

    assertThatThrownBy(() -> service.approve(SELLER, requestId)).isInstanceOf(ApiException.class);
    verify(orders, never()).cancelApprovedRequest(any());
  }

  @Test
  void rejectNeedsShipmentFirst() {
    stubOpenRequest();
    stubGroup(PREPARING, null);

    assertThatThrownBy(() -> service.reject(SELLER, requestId, new CancelRejectRequest("CJ", "1")))
        .isInstanceOf(ApiException.class);
    verify(requests, never()).decide(any(), any(), any(), any());
  }

  @Test
  void rejectAfterShipmentKeepsCarrierAndTracking() {
    stubOpenRequest();
    stubGroup(SHIPPED, "CJ");

    service.reject(SELLER, requestId, new CancelRejectRequest(" CJ ", " 689312045521 "));

    verify(requests).decide(requestId, CancelRequestRepository.REJECTED, "CJ", "689312045521");
  }

  @Test
  void decidedRequestCannotBeDecidedAgain() {
    when(requests.lockForSeller(requestId, SELLER))
        .thenReturn(Optional.of(row(CancelRequestRepository.APPROVED)));

    assertThatThrownBy(() -> service.approve(SELLER, requestId)).isInstanceOf(ApiException.class);
    verify(orders, never()).cancelApprovedRequest(any());
  }

  private void stubOpenRequest() {
    when(requests.lockForSeller(requestId, SELLER))
        .thenReturn(Optional.of(row(CancelRequestRepository.PENDING)));
  }

  private CancelRequestRow row(String status) {
    return new CancelRequestRow(
        requestId, orderId, groupId, SELLER, "CHANGED_MIND", status, Instant.now());
  }

  private void stubOrder(long buyerId) {
    OrderRow order =
        new OrderRow(
            orderId,
            "ORD-1",
            buyerId,
            PREPARING,
            10_000L,
            0L,
            0L,
            10_000L,
            Instant.now(),
            Instant.now(),
            Instant.now());
    when(repo.lockOrder(orderId)).thenReturn(Optional.of(order));
  }

  private void stubGroup(OrderState status, String carrier) {
    SellerOrderRow group =
        new SellerOrderRow(groupId, orderId, SELLER, status, 10_000L, carrier, null, null);
    when(repo.sellerOrders(orderId)).thenReturn(List.of(group));
  }
}
