package com.kovil.order.internal;

import static com.kovil.order.internal.OrderState.PAID;
import static com.kovil.order.internal.OrderState.PREPARING;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.kovil.inventory.api.InventoryApi;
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

/** S-24 buyer cancel request and seller approval, on the order service. */
class OrderCancelRequestTest {

  private static final long BUYER = 7L;
  private static final long SELLER = 3L;

  private final OrderRepository repo = mock(OrderRepository.class);
  private final PaymentApi payments = mock(PaymentApi.class);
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
  private final UUID orderId = UUID.randomUUID();
  private final UUID groupId = UUID.randomUUID();

  @Test
  void requestStoresPendingRequestForSinglePreparingGroup() {
    stub(PREPARING, List.of(group(PREPARING)));

    service.requestCancel(BUYER, orderId, "CHANGED_MIND");

    verify(repo)
        .insertCancelRequest(any(), eq(orderId), eq(groupId), eq(BUYER), eq("CHANGED_MIND"));
  }

  @Test
  void requestDefaultsReasonWhenBlank() {
    stub(PREPARING, List.of(group(PREPARING)));

    service.requestCancel(BUYER, orderId, " ");

    verify(repo)
        .insertCancelRequest(any(), eq(orderId), eq(groupId), eq(BUYER), eq("BUYER_CANCELLED"));
  }

  @Test
  void requestRejectedBeforePreparing() {
    stub(PAID, List.of(group(PAID)));

    assertThatThrownBy(() -> service.requestCancel(BUYER, orderId, null))
        .isInstanceOf(ApiException.class);

    verify(repo, never()).insertCancelRequest(any(), any(), any(), anyLong(), any());
  }

  @Test
  void requestRejectedWhenAlreadyPending() {
    stub(PREPARING, List.of(group(PREPARING)));
    when(repo.pendingCancelRequest(groupId)).thenReturn(Optional.of(pending()));

    assertThatThrownBy(() -> service.requestCancel(BUYER, orderId, null))
        .isInstanceOf(ApiException.class);

    verify(repo, never()).insertCancelRequest(any(), any(), any(), anyLong(), any());
  }

  @Test
  void buyerImmediateCancelRejectedOncePreparing() {
    stub(PREPARING, List.of(group(PREPARING)));

    assertThatThrownBy(() -> service.cancel(BUYER, orderId, null)).isInstanceOf(ApiException.class);

    verify(payments, never()).cancelForOrder(any(), any(), any());
  }

  @Test
  void approvalRefundsWithBuyerReasonAndClosesRequest() {
    stub(PREPARING, List.of(group(PREPARING)));

    service.approveCancelRequest(orderId, groupId, "CHANGED_MIND");

    verify(repo).resolveCancelRequest(groupId, "APPROVED");
    verify(payments).cancelForOrder(orderId, "CHANGED_MIND", null);
  }

  @Test
  void approvalRejectedForVirtualAccountPayment() {
    stub(PREPARING, List.of(group(PREPARING)));
    when(payments.refundAccountRequired(orderId)).thenReturn(true);

    assertThatThrownBy(() -> service.approveCancelRequest(orderId, groupId, "CHANGED_MIND"))
        .isInstanceOf(ApiException.class);

    verify(payments, never()).cancelForOrder(any(), any(), any());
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
  }

  private SellerOrderRow group(OrderState status) {
    return new SellerOrderRow(groupId, orderId, SELLER, status, 10_000L, null, null, null);
  }

  private CancelRequestRow pending() {
    return new CancelRequestRow(
        UUID.randomUUID(), orderId, groupId, BUYER, "CHANGED_MIND", "PENDING", Instant.now());
  }
}
