package com.kovil.order.internal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.kovil.cart.api.CartApi;
import com.kovil.catalog.api.CatalogSkuApi;
import com.kovil.inventory.api.InventoryApi;
import com.kovil.order.internal.OrderRows.OrderRow;
import com.kovil.promo.api.PromoApi;
import com.kovil.timedeal.api.TimeDealApi;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.context.ApplicationEventPublisher;

/**
 * N1: a payment confirmed after the reservation lapsed cancels the order (which refunds the
 * captured payment) and never commits stock. A refund failure must propagate so the event is
 * retried, not be swallowed.
 */
class OrderPaymentServiceExpiredTest {

  private static final Instant NOW = Instant.parse("2026-12-08T03:00:00Z");

  private final UUID orderId = UUID.randomUUID();
  private final OrderRepository repo = mock(OrderRepository.class);
  private final OrderService orders = mock(OrderService.class);
  private final InventoryApi inventory = mock(InventoryApi.class);
  private final ApplicationEventPublisher events = mock(ApplicationEventPublisher.class);
  private final OrderPaymentService service =
      new OrderPaymentService(
          repo,
          orders,
          inventory,
          events,
          mock(PromoApi.class),
          mock(TimeDealApi.class),
          Clock.fixed(NOW, ZoneOffset.UTC),
          mock(CartApi.class),
          mock(CatalogSkuApi.class));

  private void orderReservedUntil(Instant expiresAt) {
    OrderRow order =
        new OrderRow(
            orderId,
            "ORD-1",
            7L,
            OrderState.PENDING_PAYMENT,
            10_000L,
            0L,
            0L,
            10_000L,
            expiresAt,
            NOW.minusSeconds(900),
            null);
    when(repo.lockOrder(orderId)).thenReturn(Optional.of(order));
  }

  @Test
  void paymentAfterExpiryCancelsOrderAndNeverCommitsStock() {
    orderReservedUntil(NOW.minusSeconds(60));

    assertThat(service.markPaid(orderId)).isFalse();

    verify(orders).cancelOrder(any(), eq(OrderService.TIMEOUT_REASON));
    verifyNoInteractions(inventory, events);
  }

  @Test
  void refundFailureDuringExpiryCancelPropagatesForRetry() {
    orderReservedUntil(NOW.minusSeconds(60));
    doThrow(new IllegalStateException("PG down")).when(orders).cancelOrder(any(), anyString());

    assertThatThrownBy(() -> service.markPaid(orderId)).hasMessage("PG down");
  }

  @Test
  void stockConflictAfterCaptureCancelsForRefund() {
    orderReservedUntil(NOW.plusSeconds(600));
    when(inventory.commit(orderId)).thenReturn(false);

    assertThat(service.markPaid(orderId)).isFalse();

    verify(orders).cancelOrder(any(), eq(OrderPaymentService.STOCK_CONFLICT_REASON));
    verify(events, never()).publishEvent(any());
  }
}
