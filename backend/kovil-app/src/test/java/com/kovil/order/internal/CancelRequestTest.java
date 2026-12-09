package com.kovil.order.internal;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.kovil.inventory.api.InventoryApi;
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

/** Buyer cancel becomes a request once the seller confirmed a single-seller order (C-47, S-24). */
class CancelRequestTest {

  private static final long BUYER = 7L;

  private final UUID orderId = UUID.randomUUID();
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

  @Test
  void buyerCancelOnPreparingSingleSellerOrderCreatesRequestWithoutRefund() {
    stub(OrderState.PREPARING, List.of(group(OrderState.PREPARING)));

    service.cancel(BUYER, orderId, "CHANGE_OF_MIND");

    verify(repo).insertCancelRequest(orderId, "CHANGE_OF_MIND");
    verify(payments, never()).cancelForOrder(any(), any(), any());
  }

  @Test
  void secondBuyerCancelWhileRequestPendingIsRejected() {
    stub(OrderState.PREPARING, List.of(group(OrderState.PREPARING)));
    when(repo.cancelRequestStatus(orderId)).thenReturn(Optional.of("PENDING"));

    assertThatThrownBy(() -> service.cancel(BUYER, orderId, "CHANGE_OF_MIND"))
        .isInstanceOf(ApiException.class);

    verify(repo, never()).insertCancelRequest(any(), any());
  }

  @Test
  void sellerApprovalRefundsInFullThroughSharedCancelPath() {
    stub(OrderState.PREPARING, List.of(group(OrderState.PREPARING)));
    when(repo.cancelRequestReason(orderId)).thenReturn(Optional.of("CHANGE_OF_MIND"));

    service.approveCancelRequest(orderId);

    verify(repo).resolveCancelRequest(orderId, "APPROVED");
    verify(payments).cancelForOrder(orderId, "CHANGE_OF_MIND", null);
  }

  @Test
  void approvalWithoutPendingRequestIsRejected() {
    stub(OrderState.PREPARING, List.of(group(OrderState.PREPARING)));

    assertThatThrownBy(() -> service.approveCancelRequest(orderId))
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
    return new SellerOrderRow(
        UUID.randomUUID(), orderId, 3L, status, 10_000L, null, null, null, null);
  }
}
