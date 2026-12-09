package com.kovil.order.internal;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.kovil.address.api.CourierAddressPort;
import com.kovil.order.api.OrderDtos.ShipmentRequest;
import com.kovil.order.internal.OrderRows.SellerOrderRow;
import com.kovil.shared.web.ApiException;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.context.ApplicationEventPublisher;

/** S-24 seller side: a reject ships the parcel, and both decisions need a pending request. */
class SellerCancelRequestTest {

  private static final long SELLER = 3L;

  private final OrderRepository repo = mock(OrderRepository.class);
  private final OrderService orders = mock(OrderService.class);
  private final SellerOrderService service =
      new SellerOrderService(
          repo,
          mock(OrderViews.class),
          mock(ApplicationEventPublisher.class),
          orders,
          mock(CourierAddressPort.class));
  private final UUID groupId = UUID.randomUUID();
  private final UUID orderId = UUID.randomUUID();

  @Test
  void approveWithoutPendingRequestIsConflict() {
    stubGroup();

    assertThatThrownBy(() -> service.approveCancelRequest(SELLER, groupId))
        .isInstanceOf(ApiException.class);

    verify(orders, never()).approveCancelRequest(any(), any(), any());
  }

  @Test
  void rejectWithoutPendingRequestIsConflictAndShipsNothing() {
    stubGroup();

    assertThatThrownBy(
            () ->
                service.rejectCancelRequest(
                    SELLER, groupId, new ShipmentRequest("CJ", "689312045521")))
        .isInstanceOf(ApiException.class);

    verify(repo, never()).setShipment(any(), any(), any());
  }

  @Test
  void rejectRequiresTrackingNumberBeforeShipping() {
    stubGroup();
    when(repo.pendingCancelRequest(groupId))
        .thenReturn(
            Optional.of(
                new OrderRows.CancelRequestRow(
                    UUID.randomUUID(),
                    orderId,
                    groupId,
                    7L,
                    "CHANGED_MIND",
                    "PENDING",
                    java.time.Instant.now())));

    assertThatThrownBy(
            () -> service.rejectCancelRequest(SELLER, groupId, new ShipmentRequest("CJ", " ")))
        .isInstanceOf(ApiException.class);

    verify(repo, never()).setShipment(eq(groupId), any(), any());
  }

  private void stubGroup() {
    when(repo.lockSellerOrder(groupId, SELLER))
        .thenReturn(
            Optional.of(
                new SellerOrderRow(
                    groupId, orderId, SELLER, OrderState.PREPARING, 10_000L, null, null, null)));
  }
}
