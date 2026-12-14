package com.kovil.order.internal;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.kovil.order.internal.OrderRows.SellerOrderRow;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

/** TG-B6: a seller group whose every line came back is REFUNDED, and the order follows. */
class OrderStatusRollupTest {

  private static final UUID GROUP = UUID.randomUUID();
  private static final UUID ORDER = UUID.randomUUID();

  private final OrderRepository repo = mock(OrderRepository.class);
  private final OrderStatusRollup rollup = new OrderStatusRollup(repo);

  @org.junit.jupiter.api.BeforeEach
  void orderExists() {
    when(repo.lockOrder(ORDER)).thenReturn(Optional.of(mock(OrderRows.OrderRow.class)));
  }

  @ParameterizedTest
  @EnumSource(
      value = OrderState.class,
      names = {"DELIVERED", "PURCHASE_CONFIRMED"})
  void fullyReturnedGroupBecomesRefundedAndOrderIsRecomputed(OrderState current) {
    when(repo.lockSellerOrderById(GROUP)).thenReturn(Optional.of(group(current)));
    when(repo.sellerOrderFullyReturned(GROUP)).thenReturn(true);

    rollup.syncAfterReturn(ORDER, GROUP);

    org.mockito.InOrder order = org.mockito.Mockito.inOrder(repo);
    order.verify(repo).lockOrder(ORDER);
    order.verify(repo).lockSellerOrderById(GROUP);
    verify(repo).updateSellerOrderStatus(GROUP, OrderState.REFUNDED);
    verify(repo).syncAggregate(ORDER);
  }

  @Test
  void partialReturnKeepsTheGroupStatus() {
    when(repo.lockSellerOrderById(GROUP)).thenReturn(Optional.of(group(OrderState.DELIVERED)));
    when(repo.sellerOrderFullyReturned(GROUP)).thenReturn(false);

    rollup.syncAfterReturn(ORDER, GROUP);

    verify(repo, never()).updateSellerOrderStatus(any(), any());
    verify(repo, never()).syncAggregate(any());
  }

  @Test
  void alreadyRefundedGroupIsLeftAlone() {
    when(repo.lockSellerOrderById(GROUP)).thenReturn(Optional.of(group(OrderState.REFUNDED)));
    when(repo.sellerOrderFullyReturned(GROUP)).thenReturn(true);

    rollup.syncAfterReturn(ORDER, GROUP);

    verify(repo, never()).updateSellerOrderStatus(eq(GROUP), any());
  }

  private static SellerOrderRow group(OrderState status) {
    return new SellerOrderRow(GROUP, ORDER, 9L, status, 10_000L, null, null, null, null);
  }
}
