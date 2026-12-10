package com.kovil.order.internal;

import static com.kovil.order.internal.OrderState.PAID;
import static com.kovil.order.internal.OrderState.PREPARING;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.kovil.inventory.api.InventoryApi;
import com.kovil.order.internal.OrderRepository.CancelRequestRow;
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
import org.mockito.InOrder;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.http.HttpStatus;

class OrderCancelRequestTest {

  private static final long BUYER = 7L;
  private static final long SELLER = 3L;

  private final OrderRepository repo = mock(OrderRepository.class);
  private final PaymentApi payments = mock(PaymentApi.class);
  private final PromoApi promo = mock(PromoApi.class);
  private final InventoryApi inventory = mock(InventoryApi.class);
  private final UUID orderId = UUID.randomUUID();
  private final OrderService service =
      new OrderService(
          repo,
          mock(OrderViews.class),
          inventory,
          mock(ApplicationEventPublisher.class),
          promo,
          mock(TimeDealApi.class),
          payments,
          Clock.systemUTC());

  @Test
  void buyerCancelBeforeSellerConfirmRefundsImmediately() {
    stubOrder(PAID, List.of(group(PAID)));

    service.cancel(BUYER, orderId, "BUYER_CANCELLED", null);

    verify(payments).cancelForOrder(orderId, "BUYER_CANCELLED", null);
    verify(repo, never()).insertCancelRequest(any(), any(), anyLong(), any());
  }

  @Test
  void buyerCancelAfterSellerConfirmOnlyFilesRequest() {
    stubOrder(PREPARING, List.of(group(PREPARING)));

    service.cancel(BUYER, orderId, "CHANGED_MIND", null);

    verify(repo).insertCancelRequest(any(), eq(orderId), eq(BUYER), eq("CHANGED_MIND"));
    verify(payments, never()).cancelForOrder(any(), any(), any());
    verify(inventory, never()).release(any());
  }

  @Test
  void secondCancelWhileRequestPendingIsRejected() {
    stubOrder(PREPARING, List.of(group(PREPARING)));
    when(repo.hasPendingCancelRequest(orderId)).thenReturn(true);

    assertThatThrownBy(() -> service.cancel(BUYER, orderId, "CHANGED_MIND", null))
        .isInstanceOf(ApiException.class);

    verify(repo, never()).insertCancelRequest(any(), any(), anyLong(), any());
  }

  @Test
  void sellerApprovalRefundsThroughSharedCancelPath() {
    UUID requestId = UUID.randomUUID();
    stubOrder(PREPARING, List.of(group(PREPARING)));
    when(repo.lockPendingCancelRequest(requestId, SELLER))
        .thenReturn(
            Optional.of(
                new CancelRequestRow(requestId, orderId, "CHANGED_MIND", Instant.now(), false)));

    service.approveCancelRequest(SELLER, requestId);

    InOrder order = inOrder(payments, repo);
    order.verify(payments).cancelForOrder(orderId, "CHANGED_MIND", null);
    order.verify(repo).decideCancelRequest(requestId, "APPROVED");
  }

  @Test
  void sellerRejectionAfterShipmentWithMatchingTrackingKeepsOrderAndDoesNotRefund() {
    UUID requestId = stubPendingRequest(true);
    when(repo.sellerTrackingNos(orderId, SELLER)).thenReturn(List.of("CJ123456789"));

    service.rejectCancelRequest(SELLER, requestId, " cj123456789 ");

    verify(repo).decideCancelRequest(requestId, "REJECTED");
    verify(payments, never()).cancelForOrder(any(), any(), any());
  }

  @Test
  void rejectionBeforeShipmentIsAConflict() {
    UUID requestId = stubPendingRequest(false);
    when(repo.sellerTrackingNos(orderId, SELLER)).thenReturn(List.of());

    assertThatThrownBy(() -> service.rejectCancelRequest(SELLER, requestId, "CJ123456789"))
        .isInstanceOfSatisfying(
            ApiException.class, e -> assertThat(e.status()).isEqualTo(HttpStatus.CONFLICT));
    verify(repo, never()).decideCancelRequest(any(), any());
  }

  @Test
  void rejectionNeedsTheTrackingNumberOnRecord() {
    UUID requestId = stubPendingRequest(true);
    when(repo.sellerTrackingNos(orderId, SELLER)).thenReturn(List.of("CJ123456789"));

    for (String typed : new String[] {null, " ", "CJ000"}) {
      assertThatThrownBy(() -> service.rejectCancelRequest(SELLER, requestId, typed))
          .isInstanceOfSatisfying(
              ApiException.class,
              e -> assertThat(e.status()).isEqualTo(HttpStatus.UNPROCESSABLE_CONTENT));
    }
    verify(repo, never()).decideCancelRequest(any(), any());
  }

  private UUID stubPendingRequest(boolean shipped) {
    UUID requestId = UUID.randomUUID();
    when(repo.lockPendingCancelRequest(requestId, SELLER))
        .thenReturn(
            Optional.of(
                new CancelRequestRow(requestId, orderId, "CHANGED_MIND", Instant.now(), shipped)));
    return requestId;
  }

  @Test
  void soldOutExtendsCouponsBeforeRelease() {
    stubOrder(PAID, List.of(group(PAID)));

    service.cancelSoldOut(orderId);

    InOrder order = inOrder(promo);
    order.verify(promo).extendForSoldOut(orderId);
    order.verify(promo).release(orderId);
  }

  private void stubOrder(OrderState status, List<SellerOrderRow> groups) {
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
        UUID.randomUUID(), orderId, SELLER, status, 10_000L, null, null, null, null, null, null);
  }
}
