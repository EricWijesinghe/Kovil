package com.kovil.order.internal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.kovil.order.api.OrderDtos.Order;
import com.kovil.order.internal.OrderRows.OrderRow;
import com.kovil.order.internal.OrderRows.SellerOrderRow;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class OrderViewsCancelDeliveryTest {

  @Test
  void detailExposesCancelTimeAndSellerDeliveryTime() {
    OrderRepository repo = mock(OrderRepository.class);
    UUID orderId = UUID.randomUUID();
    Instant cancelled = Instant.parse("2026-12-08T05:51:00Z");
    Instant delivered = Instant.parse("2026-12-01T09:00:00Z");
    OrderRow row =
        new OrderRow(
            orderId,
            "KV-1",
            7L,
            OrderState.DELIVERED,
            10_000L,
            0L,
            0L,
            10_000L,
            null,
            Instant.EPOCH,
            Instant.EPOCH);
    SellerOrderRow seller =
        new SellerOrderRow(
            UUID.randomUUID(),
            orderId,
            3L,
            OrderState.DELIVERED,
            10_000L,
            "CJ",
            "123",
            Instant.EPOCH,
            delivered);
    when(repo.lines(orderId)).thenReturn(List.of());
    when(repo.sellerOrders(orderId)).thenReturn(List.of(seller));
    when(repo.cancelReason(orderId)).thenReturn(Optional.empty());
    when(repo.cancelledAt(orderId)).thenReturn(Optional.of(cancelled));

    Order detail = new OrderViews(repo).detail(row);

    assertThat(detail.cancelledAt()).isEqualTo(cancelled);
    assertThat(detail.sellers().get(0).deliveredAt()).isEqualTo(delivered);
  }

  @Test
  void activeOrderHasNoCancelTime() {
    OrderRepository repo = mock(OrderRepository.class);
    UUID orderId = UUID.randomUUID();
    OrderRow row =
        new OrderRow(
            orderId,
            "KV-2",
            7L,
            OrderState.PAID,
            10_000L,
            0L,
            0L,
            10_000L,
            null,
            Instant.EPOCH,
            Instant.EPOCH);
    when(repo.lines(orderId)).thenReturn(List.of());
    when(repo.sellerOrders(orderId)).thenReturn(List.of());
    when(repo.cancelReason(orderId)).thenReturn(Optional.empty());
    when(repo.cancelledAt(orderId)).thenReturn(Optional.empty());

    assertThat(new OrderViews(repo).detail(row).cancelledAt()).isNull();
  }
}
