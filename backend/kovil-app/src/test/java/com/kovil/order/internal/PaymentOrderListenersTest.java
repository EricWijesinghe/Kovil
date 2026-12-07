package com.kovil.order.internal;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import com.kovil.order.api.OrderPaymentApi;
import com.kovil.payment.api.PaymentEvents.PaymentConfirmed;
import com.kovil.payment.api.PaymentEvents.PaymentFailed;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class PaymentOrderListenersTest {

  @Test
  void approvedPaymentMarksOrderPaid() {
    OrderPaymentApi payments = mock(OrderPaymentApi.class);
    UUID orderId = UUID.randomUUID();
    PaymentConfirmed event = new PaymentConfirmed(orderId, UUID.randomUUID(), 15_000L, "CARD", 7L);

    new PaymentOrderListeners(mock(OrderRepository.class), payments).onPaymentConfirmed(event);

    verify(payments).markPaid(orderId);
    verify(payments, never()).markPaymentFailed(orderId);
  }

  @Test
  void paymentFailureCancelsWithoutMarkingPaid() {
    OrderPaymentApi payments = mock(OrderPaymentApi.class);
    UUID orderId = UUID.randomUUID();

    new PaymentOrderListeners(mock(OrderRepository.class), payments)
        .onPaymentFailed(new PaymentFailed(orderId, "X"));

    verify(payments).markPaymentFailed(orderId);
    verify(payments, never()).markPaid(orderId);
  }
}
