package com.kovil.order.internal;

import static com.kovil.order.internal.OrderState.PAID;
import static com.kovil.order.internal.OrderState.SHIPPED;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.kovil.inventory.api.InventoryApi;
import com.kovil.order.api.SoldOutReason;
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

class OrderSoldOutTest {

  private final OrderRepository repo = mock(OrderRepository.class);
  private final PaymentApi payments = mock(PaymentApi.class);
  private final PromoApi promo = mock(PromoApi.class);
  private final TimeDealApi timeDeals = mock(TimeDealApi.class);
  private final InventoryApi inventory = mock(InventoryApi.class);
  private final UUID orderId = UUID.randomUUID();
  private final OrderService service =
      new OrderService(
          repo,
          mock(OrderViews.class),
          inventory,
          mock(ApplicationEventPublisher.class),
          promo,
          timeDeals,
          payments,
          Clock.systemUTC());

  @Test
  void soldOutRefundsThroughSharedCancelPathAndReleasesCouponAndPoints() {
    stub(PAID, List.of(group(PAID)));

    service.cancelSoldOut(orderId, SoldOutReason.STOCK_SHORTAGE);

    verify(repo).insertSoldOut(orderId, 3L, "STOCK_SHORTAGE");
    verify(payments).cancelForOrder(orderId, OrderService.SOLD_OUT_REASON, null);
    verify(promo).release(orderId);
    verify(inventory).release(orderId);
    verify(timeDeals).release(orderId);
  }

  @Test
  void soldOutRejectsShippedGroup() {
    stub(PAID, List.of(group(SHIPPED)));

    assertThatThrownBy(() -> service.cancelSoldOut(orderId, SoldOutReason.STOCK_SHORTAGE))
        .isInstanceOf(ApiException.class);

    verify(payments, never()).cancelForOrder(any(), any(), any());
  }

  @Test
  void soldOutRejectsMultiSellerOrder() {
    stub(PAID, List.of(group(PAID), group(PAID)));

    assertThatThrownBy(() -> service.cancelSoldOut(orderId, SoldOutReason.STOCK_SHORTAGE))
        .isInstanceOf(ApiException.class);

    verify(payments, never()).cancelForOrder(any(), any(), any());
  }

  @Test
  void soldOutRejectsVirtualAccountWithoutRefundAccount() {
    stub(PAID, List.of(group(PAID)));
    when(payments.refundAccountRequired(eq(orderId))).thenReturn(true);

    assertThatThrownBy(() -> service.cancelSoldOut(orderId, SoldOutReason.STOCK_SHORTAGE))
        .isInstanceOf(ApiException.class);

    verify(payments, never()).cancelForOrder(any(), any(), any());
  }

  private void stub(OrderState status, List<SellerOrderRow> groups) {
    OrderRow order =
        new OrderRow(
            orderId,
            "ORD-1",
            7L,
            status,
            10_000L,
            0L,
            0L,
            10_000L,
            Instant.now(),
            Instant.now(),
            Instant.now());
    when(repo.lockOrder(orderId)).thenReturn(Optional.of(order));
    when(repo.sellerOrders(orderId)).thenReturn(groups);
  }

  private SellerOrderRow group(OrderState status) {
    return new SellerOrderRow(UUID.randomUUID(), orderId, 3L, status, 10_000L, null, null, null);
  }
}
