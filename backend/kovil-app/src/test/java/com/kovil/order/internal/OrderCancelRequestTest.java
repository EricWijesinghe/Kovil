package com.kovil.order.internal;

import static com.kovil.order.internal.OrderState.PAID;
import static com.kovil.order.internal.OrderState.PREPARING;
import static com.kovil.order.internal.OrderState.SHIPPED;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.kovil.inventory.api.InventoryApi;
import com.kovil.order.api.OrderDtos.CancelRequestView;
import com.kovil.order.internal.OrderRows.CancelRequestRow;
import com.kovil.order.internal.OrderRows.OrderRow;
import com.kovil.order.internal.OrderRows.SellerOrderRow;
import com.kovil.payment.api.PaymentApi;
import com.kovil.promo.api.PromoApi;
import com.kovil.shared.web.ApiException;
import com.kovil.timedeal.api.TimeDealApi;
import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.context.ApplicationEventPublisher;

/**
 * C-46 instant cancel vs C-47 cancel request: eligibility, seller decision, refund only on
 * approval.
 */
class OrderCancelRequestTest {

  private static final long BUYER = 7L;
  private static final long SELLER = 3L;

  private final OrderRepository repo = mock(OrderRepository.class);
  private final PaymentApi payments = mock(PaymentApi.class);
  private final UUID orderId = UUID.randomUUID();
  private final UUID requestId = UUID.randomUUID();
  private final OrderService service =
      new OrderService(
          repo,
          mock(OrderViews.class),
          mock(InventoryApi.class),
          mock(ApplicationEventPublisher.class),
          mock(PromoApi.class),
          mock(TimeDealApi.class),
          payments,
          Clock.systemUTC());

  @Test
  void requestCreatesOpenRequestWithoutRefund() {
    stub(PREPARING, List.of(group(PREPARING)));
    when(repo.latestCancelRequest(orderId))
        .thenReturn(Optional.of(request("REQUESTED", null, null)));

    CancelRequestView view = service.requestCancel(BUYER, orderId, "WRONG_OPTION");

    verify(repo).insertCancelRequest(any(), eq(orderId), eq(BUYER), eq("WRONG_OPTION"));
    verify(payments, never()).cancelForOrder(any(), any(), any());
    assertThat(view.status()).isEqualTo("REQUESTED");
  }

  @Test
  void requestRejectedBeforePreparation() {
    stub(PAID, List.of(group(PAID)));

    assertThatThrownBy(() -> service.requestCancel(BUYER, orderId, null))
        .isInstanceOf(ApiException.class);
    verify(repo, never()).insertCancelRequest(any(), any(), anyLong(), any());
  }

  @Test
  void requestRejectedWhenOneAlreadyOpen() {
    stub(PREPARING, List.of(group(PREPARING)));
    when(repo.lockOpenCancelRequest(orderId))
        .thenReturn(Optional.of(request("REQUESTED", null, null)));

    assertThatThrownBy(() -> service.requestCancel(BUYER, orderId, null))
        .isInstanceOf(ApiException.class);
    verify(repo, never()).insertCancelRequest(any(), any(), anyLong(), any());
  }

  @Test
  void requestRejectedForVirtualAccount() {
    stub(PREPARING, List.of(group(PREPARING)));
    when(payments.refundAccountRequired(orderId)).thenReturn(true);

    assertThatThrownBy(() -> service.requestCancel(BUYER, orderId, null))
        .isInstanceOf(ApiException.class);
    verify(repo, never()).insertCancelRequest(any(), any(), anyLong(), any());
  }

  @Test
  void instantCancelBlockedOnceSellerIsPreparing() {
    stub(PREPARING, List.of(group(PREPARING)));

    assertThatThrownBy(() -> service.cancel(BUYER, orderId, "CHANGE_OF_MIND"))
        .isInstanceOf(ApiException.class);
    verify(payments, never()).cancelForOrder(any(), any(), any());
  }

  @Test
  void approvalCancelsWithBuyerReasonAndRefunds() {
    stub(PREPARING, List.of(group(PREPARING)));
    when(repo.lockOpenCancelRequest(orderId))
        .thenReturn(Optional.of(request("REQUESTED", null, null)));

    service.approveCancelRequest(orderId);

    verify(payments).cancelForOrder(orderId, "WRONG_OPTION", null);
    verify(repo).resolveCancelRequest(requestId, "APPROVED", "SELLER_APPROVED");
  }

  @Test
  void approvalRejectedWhenAlreadyShipped() {
    stub(PREPARING, List.of(group(SHIPPED)));
    when(repo.lockOpenCancelRequest(orderId))
        .thenReturn(Optional.of(request("REQUESTED", null, null)));

    assertThatThrownBy(() -> service.approveCancelRequest(orderId))
        .isInstanceOf(ApiException.class);
    verify(payments, never()).cancelForOrder(any(), any(), any());
  }

  @Test
  void rejectionKeepsOrderAndDoesNotRefund() {
    stub(PREPARING, List.of(group(PREPARING)));
    when(repo.lockOpenCancelRequest(orderId))
        .thenReturn(Optional.of(request("REQUESTED", null, null)));

    service.rejectCancelRequest(orderId);

    verify(repo).resolveCancelRequest(requestId, "REJECTED", "SELLER_REJECTED");
    verify(payments, never()).cancelForOrder(any(), any(), any());
  }

  @Test
  void decisionWithoutOpenRequestConflicts() {
    stub(PREPARING, List.of(group(PREPARING)));

    assertThatThrownBy(() -> service.rejectCancelRequest(orderId)).isInstanceOf(ApiException.class);
  }

  @Test
  void viewIsNoneWhenBuyerNeverAsked() {
    stub(PREPARING, List.of(group(PREPARING)));

    CancelRequestView view = service.cancelRequest(BUYER, orderId);

    assertThat(view.status()).isEqualTo(OrderService.CANCEL_REQUEST_NONE);
  }

  private void stub(OrderState status, List<SellerOrderRow> groups) {
    OrderRow order =
        new OrderRow(
            orderId,
            "ORD-1",
            BUYER,
            status,
            10_000L,
            0L,
            0L,
            10_000L,
            Instant.now(),
            Instant.now(),
            Instant.now());
    when(repo.lockOrder(orderId)).thenReturn(Optional.of(order));
    when(repo.findOrder(orderId)).thenReturn(Optional.of(order));
    when(repo.sellerOrders(orderId)).thenReturn(groups);
    when(repo.lockOpenCancelRequest(orderId)).thenReturn(Optional.empty());
  }

  private CancelRequestRow request(String status, String why, Instant respondedAt) {
    return new CancelRequestRow(
        requestId, orderId, BUYER, "WRONG_OPTION", status, why, Instant.now(), respondedAt);
  }

  private SellerOrderRow group(OrderState status) {
    return new SellerOrderRow(
        UUID.randomUUID(), orderId, SELLER, status, 10_000L, null, null, null);
  }
}
