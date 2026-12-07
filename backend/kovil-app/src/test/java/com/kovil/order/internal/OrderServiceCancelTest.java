package com.kovil.order.internal;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

import com.kovil.inventory.api.InventoryApi;
import com.kovil.order.internal.OrderRows.OrderRow;
import com.kovil.payment.api.PaymentApi;
import com.kovil.promo.api.PromoApi;
import com.kovil.timedeal.api.TimeDealApi;
import java.time.Clock;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.context.ApplicationEventPublisher;

class OrderServiceCancelTest {

  @Test
  void cancelRefundsCapturedPaymentThroughPaymentApi() {
    OrderRepository repo = mock(OrderRepository.class);
    PaymentApi payments = mock(PaymentApi.class);
    OrderService service =
        new OrderService(
            repo,
            mock(OrderViews.class),
            mock(InventoryApi.class),
            mock(ApplicationEventPublisher.class),
            mock(PromoApi.class),
            mock(TimeDealApi.class),
            payments,
            Clock.systemUTC());
    UUID orderId = UUID.randomUUID();
    OrderRow order =
        new OrderRow(
            orderId,
            "ORD-1",
            7L,
            OrderState.PAID,
            10_000L,
            0L,
            0L,
            10_000L,
            Instant.now(),
            Instant.now(),
            Instant.now());

    service.cancelOrder(order, "BUYER_CANCEL");

    verify(payments).cancelForOrder(orderId, "BUYER_CANCEL", null);
  }
}
